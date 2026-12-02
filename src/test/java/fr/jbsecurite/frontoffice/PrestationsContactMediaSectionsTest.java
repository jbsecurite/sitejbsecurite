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
 * Groupes « Nos Prestations » et « Devis & Contact » de la médiathèque.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:prestacontact;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class PrestationsContactMediaSectionsTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ImageSlotRepository slotRepository;

    @Test
    @WithMockUser
    void newSectionsAreListedAndLinkedFromTheSidebar() throws Exception {
        mockMvc.perform(get("/admin/medias/prestations-gardiennage"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("nos-prestations-filtrage"),
                        containsString("nos-prestations-vip"),
                        containsString("/admin/medias/prestations-evenementiel"),
                        containsString("/admin/medias/prestations-maitre-chien"),
                        containsString("/admin/medias/contact-agents"))));
        mockMvc.perform(get("/admin/medias/prestations-evenementiel"))
                .andExpect(content().string(containsString("nos-prestations-evenementiel")));
        mockMvc.perform(get("/admin/medias/prestations-maitre-chien"))
                .andExpect(content().string(containsString("nos-prestations-cynophile")));
        mockMvc.perform(get("/admin/medias/contact-agents"))
                .andExpect(content().string(containsString("contact-agents")));
    }

    @Test
    void publicPagesKeepTheirOriginalPhotosByDefault() throws Exception {
        mockMvc.perform(get("/nos-prestations.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("/assets/images/equipe-evenement-barnum.webp"),
                        containsString("/assets/images/maitre-chien.webp"),
                        containsString("object-position:center 20%"),
                        containsString("/assets/images/vip-van-artiste.webp"))));
        mockMvc.perform(get("/devis-contact.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/assets/images/agents-nuit-rue.webp")));
    }

    @Test
    @WithMockUser
    void cropSavedInAdminIsAppliedOnNosPrestations() throws Exception {
        ImageSlot slot = slotRepository.findBySlug("nos-prestations-vip").orElseThrow();
        mockMvc.perform(post("/admin/medias/slot/" + slot.getId() + "/cadrage").with(csrf())
                        .param("section", "prestations-gardiennage")
                        .param("cropFocusX", "40")
                        .param("cropFocusY", "30")
                        .param("cropZoom", "1.4"))
                .andExpect(redirectedUrl("/admin/medias/prestations-gardiennage"));

        mockMvc.perform(get("/nos-prestations.html"))
                .andExpect(content().string(allOf(
                        containsString("is-framed"),
                        containsString("--crop-zoom:1.4"))));
    }
}
