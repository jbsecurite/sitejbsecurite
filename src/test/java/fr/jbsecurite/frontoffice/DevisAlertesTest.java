package fr.jbsecurite.frontoffice;

import fr.jbsecurite.frontoffice.model.QuoteRequest;
import fr.jbsecurite.frontoffice.repository.QuoteRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Formulaire de devis : table « devis », cloche et pages « Devis & Alertes ». */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:devis;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class DevisAlertesTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private QuoteRequestRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    private MockHttpServletRequestBuilder validQuote() {
        return post("/devis").with(csrf())
                .header("X-Requested-With", "fetch")
                .param("mission", "gardiennage")
                .param("urgence", "urgence_24h")
                .param("date_debut", "2027-01-10").param("date_fin", "2027-01-12")
                .param("heure_debut", "20:00").param("heure_fin", "06:00")
                .param("nom", "Jean Dupont")
                .param("societe", "ACME")
                .param("telephone", "06 12 34 56 78")
                .param("email", "jean@example.com")
                .param("details", "Site industriel, 2 agents de nuit")
                .param("consentement_rgpd", "on");
    }

    @Test
    void validQuoteIsSavedInTheDevisTable() throws Exception {
        mockMvc.perform(validQuote())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true));

        List<QuoteRequest> all = repository.findAll();
        assertThat(all).hasSize(1);
        QuoteRequest q = all.get(0);
        assertThat(q.getNom()).isEqualTo("Jean Dupont");
        assertThat(q.isUrgent()).isTrue();
        assertThat(q.isUnread()).isTrue();
    }

    @Test
    void invalidQuoteIsRejected() throws Exception {
        mockMvc.perform(post("/devis").with(csrf()).header("X-Requested-With", "fetch")
                        .param("mission", "gardiennage").param("urgence", "ponctuel")
                        .param("nom", "Jean").param("telephone", "0612345678")
                        .param("email", "pas-un-email").param("consentement_rgpd", "on"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ok").value(false));
        mockMvc.perform(post("/devis").with(csrf()).param("mission", "inconnue"))
                .andExpect(status().isSeeOther())
                .andExpect(redirectedUrl("/devis-contact.html?erreur=1"));
        assertThat(repository.count()).isZero();
    }

    private MockHttpServletRequestBuilder quoteWith(String dateDebut, String dateFin, String heureDebut, String heureFin) {
        return post("/devis").with(csrf()).header("X-Requested-With", "fetch")
                .param("mission", "gardiennage").param("urgence", "ponctuel")
                .param("date_debut", dateDebut).param("date_fin", dateFin)
                .param("heure_debut", heureDebut).param("heure_fin", heureFin)
                .param("nom", "Jean").param("telephone", "0612345678")
                .param("email", "jean@example.com").param("consentement_rgpd", "on");
    }

    @Test
    void datesAndHoursAreRequiredAndSaved() throws Exception {
        mockMvc.perform(quoteWith("2027-01-10", "", "08:00", "18:00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Les dates de début et de fin sont obligatoires."));
        mockMvc.perform(quoteWith("2027-01-10", "2027-01-12", "", "18:00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Les heures de début et de fin sont obligatoires."));
        mockMvc.perform(quoteWith("2027-01-12", "2027-01-10", "08:00", "18:00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("La date de fin doit être postérieure ou égale à la date de début."));
        assertThat(repository.count()).isZero();

        mockMvc.perform(validQuote()).andExpect(status().isOk());
        QuoteRequest q = repository.findAll().get(0);
        assertThat(q.getDateDebut()).isEqualTo("2027-01-10");
        assertThat(q.getDateFin()).isEqualTo("2027-01-12");
        assertThat(q.getHeureDebut()).isEqualTo("20:00");
        assertThat(q.getHeureFin()).isEqualTo("06:00");
    }

    @Test
    void honeypotSubmissionsAreIgnored() throws Exception {
        mockMvc.perform(validQuote().param("site_web", "http://spam.example"))
                .andExpect(status().isOk());
        assertThat(repository.count()).isZero();
    }

    @Test
    void publicFormPostsToTheBackOffice() throws Exception {
        mockMvc.perform(get("/devis-contact.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("action=\"/devis\""),
                        containsString("name=\"_csrf\""),
                        containsString("name=\"site_web\""),
                        containsString("https://www.instagram.com/jb_securite/"),
                        containsString("https://www.facebook.com/people/JB-Secu/61579480097419/"))));
    }

    @Test
    @WithMockUser
    void bellShowsUnreadQuotesAndOpeningMarksThemRead() throws Exception {
        mockMvc.perform(validQuote()).andExpect(status().isOk());
        Long id = repository.findAll().get(0).getId();

        mockMvc.perform(get("/admin"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("data-quote-badge"),
                        containsString("Jean Dupont"),
                        containsString("/admin/devis/" + id))));

        mockMvc.perform(get("/admin/devis"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Jean Dupont")));

        mockMvc.perform(get("/admin/devis/" + id))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Site industriel, 2 agents de nuit"),
                        containsString("jean@example.com"))));

        assertThat(repository.findById(id).orElseThrow().isUnread()).isFalse();
        mockMvc.perform(get("/admin"))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("data-quote-badge"))));
    }
}
