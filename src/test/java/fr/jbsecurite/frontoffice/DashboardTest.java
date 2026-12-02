package fr.jbsecurite.frontoffice;

import fr.jbsecurite.frontoffice.repository.QuoteRequestRepository;
import org.junit.jupiter.api.BeforeEach;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tableau de bord : chiffres et listes tirés des vraies données du site. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:dashboard;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class DashboardTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private QuoteRequestRepository quotes;

    @BeforeEach
    void clean() {
        quotes.deleteAll();
    }

    @Test
    @WithMockUser
    void dashboardShowsTheRealPagesPhonesAndMedia() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Supervision Générale &amp; CMS"),
                        containsString("1. Accueil"),
                        containsString("4. Devis &amp; Contact"),
                        containsString("/admin/pages?onglet=prestations"),
                        containsString("07 86 74 77 59"),
                        containsString("Médias hébergés"))));
    }

    @Test
    @WithMockUser
    void anUrgentQuoteAppearsInTheCountersAndTheActivityFeed() throws Exception {
        mockMvc.perform(post("/devis").with(csrf())
                        .header("X-Requested-With", "fetch")
                        .param("mission", "gardiennage")
                        .param("urgence", "urgence_24h")
                        .param("date_debut", "2027-01-10").param("date_fin", "2027-01-12")
                        .param("heure_debut", "20:00").param("heure_fin", "06:00")
                        .param("nom", "Jean Dupont")
                        .param("societe", "ACME")
                        .param("telephone", "06 12 34 56 78")
                        .param("email", "jean@example.com")
                        .param("details", "Site industriel")
                        .param("consentement_rgpd", "on"))
                .andExpect(status().isOk());
        Long id = quotes.findAll().get(0).getId();

        mockMvc.perform(get("/admin"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("1 urgent"),
                        containsString("Nouvelle demande de devis urgente"),
                        containsString("Jean Dupont (ACME)"),
                        containsString("/admin/devis/" + id),
                        containsString("Réf. DEV-" + id))));
    }
}
