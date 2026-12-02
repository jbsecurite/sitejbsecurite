package fr.jbsecurite.frontoffice;

import fr.jbsecurite.frontoffice.model.Partner;
import fr.jbsecurite.frontoffice.repository.PartnerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * L'écran « Partenaires » de la médiathèque et le bandeau défilant de l'accueil :
 * ajout avec cadrage rond, apparition sur le site public, puis suppression.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PartnersTest {

    private static final String TEST_NAME = "Partenaire de test automatisé";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PartnerRepository partnerRepository;

    @Test
    @WithMockUser
    void partnersScreenIsReachableFromTheMediaSubmenu() throws Exception {
        mockMvc.perform(get("/admin/medias/partenaires"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ajouter un partenaire")))
                .andExpect(content().string(containsString("Cadrage rond")));

        mockMvc.perform(get("/admin/medias"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/admin/medias/partenaires")));
    }

    @Test
    @WithMockUser
    void addedPartnerScrollsOnTheHomePageThenDisappearsOnceDeleted() throws Exception {
        mockMvc.perform(multipart("/admin/medias/partenaires/ajouter")
                        .file(new MockMultipartFile("file", "logo.png", "image/png", pngBytes()))
                        .param("name", TEST_NAME)
                        .param("websiteUrl", "https://exemple.fr")
                        .param("zoom", "1.4")
                        .param("offsetX", "-8")
                        .param("offsetY", "3")
                        .with(csrf()))
                .andExpect(redirectedUrl("/admin/medias/partenaires"));

        List<Partner> added = partnerRepository.findAllByOrderByPositionAscIdAsc().stream()
                .filter(p -> TEST_NAME.equals(p.getName()))
                .toList();
        assertThat(added).hasSize(1);
        Partner partner = added.get(0);
        assertThat(partner.getLogoZoom()).isEqualTo(1.4);
        assertThat(partner.getLogo()).isNotNull();

        try {
            // Le bandeau défilant apparaît et porte le cadrage rond choisi.
            mockMvc.perform(get("/index.html"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("partners__track")))
                    .andExpect(content().string(containsString(TEST_NAME)))
                    .andExpect(content().string(containsString("scale(1.40)")));

            // Le logo n'apparaît pas dans la Galerie Photo (médiathèque).
            String logoFile = partner.getLogo().getStoredFileName();
            mockMvc.perform(get("/admin/medias"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString(logoFile))));
        } finally {
            mockMvc.perform(post("/admin/medias/partenaires/{id}/supprimer", partner.getId()).with(csrf()))
                    .andExpect(redirectedUrl("/admin/medias/partenaires"));
        }

        assertThat(partnerRepository.findById(partner.getId())).isEmpty();
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(TEST_NAME))));
    }

    /** Un vrai PNG minimal : la médiathèque refuse tout ce qui n'a pas une signature d'image valide. */
    private static byte[] pngBytes() throws Exception {
        var out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB), "png", out);
        return out.toByteArray();
    }
}
