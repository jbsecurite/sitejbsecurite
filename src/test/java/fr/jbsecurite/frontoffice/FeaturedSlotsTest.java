package fr.jbsecurite.frontoffice;

import fr.jbsecurite.frontoffice.model.MediaAsset;
import fr.jbsecurite.frontoffice.repository.MediaAssetRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * « Photos mises en avant » : emplacements fixes. Retirer une photo laisse son
 * emplacement vide, et une autre peut être déposée exactement au même endroit.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:featuredslots;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class FeaturedSlotsTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MediaAssetRepository mediaRepository;

    @Test
    @WithMockUser
    void aRemovedPhotoLeavesItsSlotEmptyAndAnotherCanTakeTheSamePlace() throws Exception {
        mockMvc.perform(get("/admin/medias")).andExpect(status().isOk()); // range les données d'origine
        List<MediaAsset> featured = mediaRepository.findByFeaturedTrueOrderByFeaturedOrderAsc().stream()
                .filter(MediaAsset::isInGallery).toList();
        assertThat(featured.size()).isGreaterThanOrEqualTo(3);

        MediaAsset removed = featured.get(1);
        int slot = removed.getFeaturedOrder();
        MediaAsset after = featured.get(2);
        int afterSlot = after.getFeaturedOrder();

        mockMvc.perform(post("/admin/medias/" + removed.getId() + "/retirer-vedette").with(csrf()))
                .andExpect(status().isOk());

        // L'emplacement reste vide et les suivantes ne bougent pas.
        assertThat(mediaRepository.findById(after.getId()).orElseThrow().getFeaturedOrder()).isEqualTo(afterSlot);
        mockMvc.perform(get("/admin/medias"))
                .andExpect(content().string(containsString("Emplacement " + (slot + 1) + "</span>")))
                .andExpect(content().string(containsString("Emplacement vide")));

        MediaAsset replacement = mediaRepository.findAll().stream()
                .filter(a -> !a.isFeatured() && !a.getId().equals(removed.getId()))
                .findFirst().orElseThrow();
        mockMvc.perform(post("/admin/medias/vedette/emplacement")
                        .param("id", replacement.getId().toString())
                        .param("slot", String.valueOf(slot))
                        .with(csrf()))
                .andExpect(status().isOk());

        MediaAsset placed = mediaRepository.findById(replacement.getId()).orElseThrow();
        assertThat(placed.isFeatured()).isTrue();
        assertThat(placed.isInGallery()).isTrue();
        assertThat(placed.getFeaturedOrder()).isEqualTo(slot);
        assertThat(mediaRepository.findById(after.getId()).orElseThrow().getFeaturedOrder()).isEqualTo(afterSlot);
    }

    @Test
    @WithMockUser
    void deleteButtonInTheFeaturedSectionOnlyRemovesThePhotoFromTheSelection() throws Exception {
        mockMvc.perform(get("/admin/medias")).andExpect(status().isOk());
        MediaAsset asset = mediaRepository.findByFeaturedTrueOrderByFeaturedOrderAsc().stream()
                .filter(MediaAsset::isInGallery).findFirst().orElseThrow();

        mockMvc.perform(get("/admin/medias"))
                .andExpect(content().string(containsString("/admin/medias/" + asset.getId() + "/sortir-vedette")));

        mockMvc.perform(post("/admin/medias/" + asset.getId() + "/sortir-vedette").with(csrf()))
                .andExpect(status().is3xxRedirection());

        // La photo existe toujours (fichier et fiche), elle n'est simplement plus mise en avant.
        MediaAsset reloaded = mediaRepository.findById(asset.getId()).orElseThrow();
        assertThat(reloaded.isFeatured()).isFalse();
        assertThat(reloaded.isInGallery()).isTrue();
    }

    @Test
    @WithMockUser
    void aPhotoTakesTheFormatOfItsSlotNotItsOwn() throws Exception {
        mockMvc.perform(get("/admin/medias")).andExpect(status().isOk());
        MediaAsset normal = mediaRepository.findAll().stream()
                .filter(a -> !a.isFeatured() && a.getGallerySize() == null && a.isInGallery())
                .findFirst().orElseThrow();

        // Emplacement 1 = grand format : la photo (format normal) s'y affiche en grand.
        mockMvc.perform(post("/admin/medias/vedette/emplacement")
                        .param("id", normal.getId().toString())
                        .param("slot", "0")
                        .with(csrf()))
                .andExpect(status().isOk());

        MediaAsset placed = mediaRepository.findById(normal.getId()).orElseThrow();
        assertThat(placed.getGallerySizeClass()).isEqualTo("gal__item--big");
        assertThat(placed.getGallerySize()).isNull(); // son format propre n'est pas modifié
    }

    @Test
    @WithMockUser
    void movingBetweenTwoSlotsSwapsThePhotos() throws Exception {
        mockMvc.perform(get("/admin/medias")).andExpect(status().isOk());
        List<MediaAsset> featured = mediaRepository.findByFeaturedTrueOrderByFeaturedOrderAsc().stream()
                .filter(MediaAsset::isInGallery).toList();
        assertThat(featured.size()).isGreaterThanOrEqualTo(2);
        MediaAsset a = featured.get(0);
        MediaAsset b = featured.get(featured.size() - 1);
        int slotA = a.getFeaturedOrder();
        int slotB = b.getFeaturedOrder();

        mockMvc.perform(post("/admin/medias/vedette/emplacement")
                        .param("id", a.getId().toString())
                        .param("slot", String.valueOf(slotB))
                        .with(csrf()))
                .andExpect(status().isOk());

        assertThat(mediaRepository.findById(a.getId()).orElseThrow().getFeaturedOrder()).isEqualTo(slotB);
        assertThat(mediaRepository.findById(b.getId()).orElseThrow().getFeaturedOrder()).isEqualTo(slotA);
    }
}
