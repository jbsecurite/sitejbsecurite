package fr.jbsecurite.frontoffice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Formulaires « Nos Prestations », « Notre Équipe » et « Devis & Contact » de l'Éditeur Front-End. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:textpages;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class TextPagesEditorTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser
    void editorShowsOneFormPerPage() throws Exception {
        mockMvc.perform(get("/admin/pages"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-panel=\"prestations\"")))
                .andExpect(content().string(containsString("data-panel=\"equipe\"")))
                .andExpect(content().string(containsString("data-panel=\"contact\"")))
                .andExpect(content().string(containsString("id=\"tp-prestations-introTitle\"")))
                .andExpect(content().string(containsString("id=\"tp-equipe-stat1Value\"")))
                .andExpect(content().string(containsString("id=\"tp-contact-faq1Question\"")));
    }

    @Test
    void publicPagesRenderOriginalTexts() throws Exception {
        mockMvc.perform(get("/nos-prestations.html")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Sécurité Intégrale")));
        mockMvc.perform(get("/notre-equipe.html")).andExpect(status().isOk())
                .andExpect(content().string(containsString("data-count=\"100\"")));
        mockMvc.perform(get("/devis-contact.html")).andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"tel:+33762107418\"")))
                .andExpect(content().string(containsString("contact@jbsecurite.fr")));
    }

    @Test
    @WithMockUser
    void draftIsPublishedOnlyWhenRequested() throws Exception {
        mockMvc.perform(post("/admin/pages/contact/draft").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"introTitle\":\"Titre modifié pour le test\",\"urgentPhone\":\"06 11 22 33 44\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/devis-contact.html"))
                .andExpect(content().string(not(containsString("Titre modifié pour le test"))));
        mockMvc.perform(get("/admin/pages/contact/preview"))
                .andExpect(content().string(containsString("Titre modifié pour le test")));

        mockMvc.perform(post("/admin/pages/contact/publish").with(csrf()))
                .andExpect(redirectedUrl("/admin/pages?onglet=contact"))
                .andExpect(flash().attributeExists("publishSuccess"));

        mockMvc.perform(get("/devis-contact.html"))
                .andExpect(content().string(containsString("Titre modifié pour le test")))
                .andExpect(content().string(containsString("href=\"tel:+33611223344\"")));
    }

    @Test
    @WithMockUser
    void blankFieldBlocksPublication() throws Exception {
        mockMvc.perform(post("/admin/pages/equipe/draft").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hrTitle\":\"   \"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/admin/pages/equipe/publish").with(csrf()))
                .andExpect(redirectedUrl("/admin/pages?onglet=equipe"))
                .andExpect(flash().attributeExists("publishErrors"));
    }
}
