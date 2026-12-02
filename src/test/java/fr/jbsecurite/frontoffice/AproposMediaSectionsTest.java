package fr.jbsecurite.frontoffice;

import fr.jbsecurite.frontoffice.model.ImageSlot;
import fr.jbsecurite.frontoffice.repository.ImageSlotRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Groupe « À propos » de la médiathèque : les photos de la page Notre Équipe
 * (organigramme et mosaïque) se gèrent comme celles de la page d'accueil.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:apropos;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class AproposMediaSectionsTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ImageSlotRepository slotRepository;

    @Test
    @WithMockUser
    void organigrammeSectionListsItsThreeSlots() throws Exception {
        mockMvc.perform(get("/admin/medias/apropos-organigramme"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("apropos-commandement"),
                        containsString("apropos-unite-1"),
                        containsString("apropos-unite-2"),
                        containsString("/admin/medias/apropos-organigramme"),
                        containsString("/admin/medias/apropos-mosaique"))));
    }

    @Test
    @WithMockUser
    void mosaiqueSectionListsItsSixSlots() throws Exception {
        mockMvc.perform(get("/admin/medias/apropos-mosaique"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("apropos-mosaique-1"),
                        containsString("apropos-mosaique-6"))));
    }

    @Test
    void notreEquipeKeepsItsOriginalPhotosByDefault() throws Exception {
        mockMvc.perform(get("/notre-equipe.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("/assets/images/cynophile-duo-porsche.webp"),
                        containsString("/assets/images/equipe-festival-exterieur.webp"),
                        containsString("/assets/images/agent-portrait.webp"),
                        containsString("object-fit:contain;background:var(--navy)"),
                        containsString("cover cover-top"))));
    }

    @Test
    @WithMockUser
    void cropSavedInAdminIsAppliedOnNotreEquipe() throws Exception {
        ImageSlot slot = slotRepository.findBySlug("apropos-mosaique-5").orElseThrow();
        mockMvc.perform(post("/admin/medias/slot/" + slot.getId() + "/cadrage").with(csrf())
                        .param("section", "apropos-mosaique")
                        .param("cropFocusX", "30")
                        .param("cropFocusY", "20")
                        .param("cropZoom", "1.5"))
                .andExpect(redirectedUrl("/admin/medias/apropos-mosaique"));

        mockMvc.perform(get("/notre-equipe.html"))
                .andExpect(content().string(allOf(
                        containsString("is-framed"),
                        containsString("--crop-zoom:1.5"))));
    }
}
