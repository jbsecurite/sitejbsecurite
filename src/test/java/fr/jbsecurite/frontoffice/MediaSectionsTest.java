package fr.jbsecurite.frontoffice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Les trois écrans « par section » de la médiathèque, et le fait que la page
 * d'accueil publique continue d'afficher les photos d'origine de la Galerie
 * Opérationnelle tant qu'aucune n'a été remplacée depuis l'admin.
 */
@SpringBootTest
@AutoConfigureMockMvc
class MediaSectionsTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser
    void heroSectionListsItsSlots() throws Exception {
        mockMvc.perform(get("/admin/medias/hero"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Section Hero")))
                .andExpect(content().string(containsString("hero-accueil")));
    }

    @Test
    @WithMockUser
    void engagementSectionListsThePresentationSlotWithItsCaption() throws Exception {
        mockMvc.perform(get("/admin/medias/engagement"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Engagement Institutionnel &amp; Rigueur")))
                .andExpect(content().string(containsString("accueil-presentation")))
                .andExpect(content().string(containsString("name=\"title\"")))
                .andExpect(content().string(containsString("name=\"description\"")));
    }

    @Test
    @WithMockUser
    void operationalGallerySectionListsItsFourSlots() throws Exception {
        mockMvc.perform(get("/admin/medias/galerie-operationnelle"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("galerie-operationnelle-1")))
                .andExpect(content().string(containsString("galerie-operationnelle-2")))
                .andExpect(content().string(containsString("galerie-operationnelle-3")))
                .andExpect(content().string(containsString("galerie-operationnelle-4")));
    }

    @Test
    @WithMockUser
    void expertisesSectionListsThePoleSlots() throws Exception {
        mockMvc.perform(get("/admin/medias/expertises"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("prestation-evenementiel")))
                .andExpect(content().string(containsString("prestation-cynophile")))
                .andExpect(content().string(containsString("prestation-filtrage")))
                .andExpect(content().string(containsString("prestation-vip")));
    }

    @Test
    @WithMockUser
    void sidebarSubmenuLinksTheFourSections() throws Exception {
        mockMvc.perform(get("/admin/medias"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/admin/medias/hero")))
                .andExpect(content().string(containsString("/admin/medias/galerie-operationnelle")))
                .andExpect(content().string(containsString("/admin/medias/engagement")))
                .andExpect(content().string(containsString("/admin/medias/expertises")));
    }

    @Test
    void homePageStillShowsTheOriginalOperationalPhotos() throws Exception {
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("equipe-entree-etablissement.webp")))
                .andExpect(content().string(containsString("cynophile-duo-porsche.webp")))
                .andExpect(content().string(containsString("equipe-festival-exterieur.webp")))
                .andExpect(content().string(containsString("equipe-discotheque.webp")));
    }
}
