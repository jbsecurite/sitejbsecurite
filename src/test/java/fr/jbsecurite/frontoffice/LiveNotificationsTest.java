package fr.jbsecurite.frontoffice;

import fr.jbsecurite.frontoffice.repository.QuoteRequestRepository;
import org.junit.jupiter.api.BeforeEach;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Alertes en direct du back-office : état interrogé toutes les quelques secondes. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:livenotif;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class LiveNotificationsTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private QuoteRequestRepository quotes;

    @BeforeEach
    void clean() {
        quotes.deleteAll();
    }

    @Test
    void stateRequiresLogin() throws Exception {
        mockMvc.perform(get("/admin/notifications/etat"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @WithMockUser
    void newQuoteShowsUpInTheLiveState() throws Exception {
        mockMvc.perform(get("/admin/notifications/etat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadQuotes").value(0));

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

        mockMvc.perform(get("/admin/notifications/etat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadQuotes").value(1))
                .andExpect(jsonPath("$.latestQuote.id").value(id))
                .andExpect(jsonPath("$.latestQuote.nom").value("Jean Dupont"))
                .andExpect(jsonPath("$.latestQuote.urgent").value(true));
    }

    @Test
    @WithMockUser
    void adminPagesLoadTheLiveAlertScript() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/admin/notifications/etat")))
                .andExpect(content().string(containsString("data-live-link=\"devis\"")));
    }
}
