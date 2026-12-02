package fr.jbsecurite.frontoffice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Écran « Section Hero » : les 4 photos du diaporama, leurs textes et la carte sous le logo. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:heroeditor;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class HeroEditorTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser
    void editorListsTheFourSlidesAndTheCard() throws Exception {
        mockMvc.perform(get("/admin/medias/hero"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"photo-1\"")))
                .andExpect(content().string(containsString("id=\"photo-4\"")))
                .andExpect(content().string(containsString("/admin/medias/hero/diaporama/2/textes")))
                .andExpect(content().string(containsString("/admin/medias/hero/carte")))
                .andExpect(content().string(containsString("equipe-banniere.webp")))
                .andExpect(content().string(containsString("equipe-scene-festival.webp")));
    }

    @Test
    void homePageShowsTheOriginalHeroPhotos() throws Exception {
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("equipe-banniere.webp")))
                .andExpect(content().string(containsString("palpation-discotheque.webp")))
                .andExpect(content().string(containsString("equipe-scene-festival.webp")))
                .andExpect(content().string(containsString("data-label=\"Effectifs Qualifiés\"")));
    }

    @Test
    @WithMockUser
    void slideTextsAndCardReachTheHomePage() throws Exception {
        mockMvc.perform(post("/admin/medias/hero/diaporama/3/textes").with(csrf())
                        .param("kicker", "Unité Canine")
                        .param("title", "Ronde de nuit sur site industriel")
                        .param("tag", "Amiens Nord"))
                .andExpect(redirectedUrl("/admin/medias/hero#photo-3"))
                .andExpect(flash().attributeExists("success"));
        mockMvc.perform(post("/admin/medias/hero/carte").with(csrf())
                        .param("title", "JB SÉCURITÉ")
                        .param("text", "Astreinte 24h/24 dans toute la Somme."))
                .andExpect(flash().attributeExists("success"));

        mockMvc.perform(get("/index.html"))
                .andExpect(content().string(containsString("data-title=\"Ronde de nuit sur site industriel\"")))
                .andExpect(content().string(containsString("data-tag=\"Amiens Nord\"")))
                .andExpect(content().string(containsString("Astreinte 24h/24 dans toute la Somme.")));
    }

    @Test
    @WithMockUser
    void emptySlideTextIsRejected() throws Exception {
        mockMvc.perform(post("/admin/medias/hero/diaporama/2/textes").with(csrf())
                        .param("kicker", " ")
                        .param("title", "Titre")
                        .param("tag", "Contexte"))
                .andExpect(flash().attributeExists("error"));
    }
}
