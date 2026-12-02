package fr.jbsecurite.frontoffice;

import fr.jbsecurite.frontoffice.repository.ImageSlotRepository;
import fr.jbsecurite.frontoffice.seeder.ImageSlotSeeder;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sous-section « Engagement Institutionnel & Rigueur » de la médiathèque : la
 * légende saisie dans l'admin remplace celle d'origine sous la photo de
 * présentation de la page d'accueil. Base en mémoire : rien n'est écrit dans ./data.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:engagement;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class EngagementSectionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ImageSlotRepository slotRepository;

    @Test
    @WithMockUser
    void captionEditedInTheAdminIsShownOnTheHomePage() throws Exception {
        mockMvc.perform(get("/index.html"))
                .andExpect(content().string(containsString(ImageSlotSeeder.ACCUEIL_PRESENTATION_FALLBACK_TITLE)));

        Long slotId = slotRepository.findBySlug(ImageSlotSeeder.ACCUEIL_PRESENTATION_SLUG).orElseThrow().getId();
        mockMvc.perform(post("/admin/medias/slot/" + slotId + "/cadrage").with(csrf())
                        .param("section", "engagement")
                        .param("cropFocusX", "40")
                        .param("cropFocusY", "30")
                        .param("cropZoom", "1.2")
                        .param("title", "Direction Générale")
                        .param("description", "Siège social d'Amiens"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/medias/engagement"));

        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Direction Générale")))
                .andExpect(content().string(containsString("Siège social d&#39;Amiens")))
                .andExpect(content().string(containsString("--crop-zoom:1.20")));
    }
}
