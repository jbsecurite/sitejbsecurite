package fr.jbsecurite.frontoffice;

import fr.jbsecurite.frontoffice.model.ImageSlot;
import fr.jbsecurite.frontoffice.repository.ImageSlotRepository;
import fr.jbsecurite.frontoffice.model.MediaAsset;
import fr.jbsecurite.frontoffice.repository.MediaAssetRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Vidéos dans la galerie : ajout depuis la médiathèque, affichage public, refus pour les emplacements de page. */
@SpringBootTest
@AutoConfigureMockMvc
class GalleryVideoTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MediaAssetRepository mediaRepository;

    @Autowired
    private ImageSlotRepository slotRepository;

    /** En-tête minimal d'un fichier MP4 (boîte « ftyp », marque isom). */
    private static byte[] fakeMp4() {
        byte[] bytes = new byte[64];
        byte[] head = "\0\0\0 ftypisom\0\0\u0002\0".getBytes(StandardCharsets.ISO_8859_1);
        System.arraycopy(head, 0, bytes, 0, head.length);
        return bytes;
    }

    @Test
    @WithMockUser
    void aVideoCanBeAddedToThePublicGallery() throws Exception {
        String alt = "Vidéo de test de la galerie";
        mockMvc.perform(multipart("/admin/medias/televerser")
                        .file(new MockMultipartFile("file", "mission.mp4", "video/mp4", fakeMp4()))
                        .param("altText", alt)
                        .param("gallery", "true")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("success", "Vidéo ajoutée à la médiathèque et à la galerie photo publique."));

        MediaAsset saved = mediaRepository.findAll().stream()
                .filter(a -> alt.equals(a.getAltText())).findFirst().orElseThrow();
        assertThat(saved.isVideo()).isTrue();
        assertThat(saved.getContentType()).isEqualTo("video/mp4");
        assertThat(saved.getStoredFileName()).endsWith(".mp4");

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-type=\"video\"")))
                .andExpect(content().string(containsString("<video class=\"is-framed\" src=\"/media/" + saved.getStoredFileName())));

        mockMvc.perform(get("/admin/medias"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("src=\"/media/" + saved.getStoredFileName() + "#t=0.1\"")));
    }

    @Test
    @WithMockUser
    void aVideoCannotReplaceAPageImage() throws Exception {
        ImageSlot slot = slotRepository.findAll().get(0);
        Long before = slot.getCurrentMedia() != null ? slot.getCurrentMedia().getId() : null;

        mockMvc.perform(multipart("/admin/medias/{id}/remplacer", slot.getId())
                        .file(new MockMultipartFile("file", "mission.mp4", "video/mp4", fakeMp4()))
                        .param("altText", "Vidéo refusée")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("error", "Format d'image non reconnu. Formats acceptés : JPEG, PNG, WEBP, GIF."));

        ImageSlot after = slotRepository.findById(slot.getId()).orElseThrow();
        assertThat(after.getCurrentMedia() != null ? after.getCurrentMedia().getId() : null).isEqualTo(before);
    }
}
