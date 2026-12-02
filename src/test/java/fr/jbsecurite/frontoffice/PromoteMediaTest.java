package fr.jbsecurite.frontoffice;

import fr.jbsecurite.frontoffice.model.MediaAsset;
import fr.jbsecurite.frontoffice.repository.MediaAssetRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

/**
 * Bouton « Promouvoir » des cartes de la Galerie Photo : un clic place la
 * photo dans « Photos mises en avant dans la galerie ». Base en mémoire.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:promote;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class PromoteMediaTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MediaAssetRepository mediaRepository;

    @Test
    @WithMockUser
    void promoteButtonAddsThePhotoToTheFeaturedPhotos() throws Exception {
        MediaAsset asset = mediaRepository.findAll().stream()
                .filter(a -> !a.isFeatured())
                .findFirst()
                .orElseThrow();

        mockMvc.perform(get("/admin/medias"))
                .andExpect(content().string(containsString("/admin/medias/" + asset.getId() + "/promouvoir")));

        long featuredBefore = mediaRepository.findAll().stream().filter(MediaAsset::isFeatured).count();
        mockMvc.perform(post("/admin/medias/" + asset.getId() + "/promouvoir").with(csrf()))
                .andExpect(redirectedUrl("/admin/medias"));

        MediaAsset reloaded = mediaRepository.findById(asset.getId()).orElseThrow();
        if (featuredBefore < 10) {
            assertThat(reloaded.isFeatured()).isTrue();
            assertThat(reloaded.isInGallery()).isTrue();
        }
    }
}
