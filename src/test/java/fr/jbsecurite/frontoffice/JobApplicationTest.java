package fr.jbsecurite.frontoffice;

import fr.jbsecurite.frontoffice.model.JobApplication;
import fr.jbsecurite.frontoffice.repository.JobApplicationRepository;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Formulaire RH de la page Notre équipe → onglet « Candidatures RH » de Devis &amp; Alertes. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:candidatures;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class JobApplicationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JobApplicationRepository repository;

    @Test
    void teamPageFormPostsToTheServer() throws Exception {
        mockMvc.perform(get("/notre-equipe.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("action=\"/candidature\"")))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
    }

    @Test
    @WithMockUser
    void applicationIsSavedAndShownInTheBackOffice() throws Exception {
        mockMvc.perform(post("/candidature").with(csrf()).header("X-Requested-With", "fetch")
                        .param("nom", "Karim Benali")
                        .param("telephone", "06 12 34 56 78")
                        .param("email", "karim.benali@example.com")
                        .param("carte_pro", "CAR-080-2031-01-01-12345678")
                        .param("specialite", "Agent Cynophile / Maître-chien")
                        .param("disponibilites", "Nuits uniquement"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true));

        JobApplication saved = repository.findAllByOrderByCreatedAtDesc().stream()
                .filter(a -> a.getNom().equals("Karim Benali")).findFirst().orElseThrow();
        assertThat(saved.isUnread()).isTrue();
        assertThat(saved.getEmail()).isEqualTo("karim.benali@example.com");

        mockMvc.perform(get("/admin/notifications/etat"))
                .andExpect(jsonPath("$.latestApplication.nom").value("Karim Benali"));
        mockMvc.perform(get("/admin/devis").param("onglet", "candidatures"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Karim Benali")))
                .andExpect(content().string(containsString("Candidatures RH")));
        mockMvc.perform(get("/admin/devis/candidatures/" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("CAR-080-2031-01-01-12345678")));

        assertThat(repository.findById(saved.getId()).orElseThrow().isUnread()).isFalse();
    }

    @Test
    void invalidApplicationIsRejected() throws Exception {
        mockMvc.perform(post("/candidature").with(csrf()).header("X-Requested-With", "fetch")
                        .param("nom", "Test")
                        .param("telephone", "06 12 34 56 78")
                        .param("carte_pro", "")
                        .param("specialite", "Agent Cynophile / Maître-chien")
                        .param("disponibilites", "Nuits uniquement"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(containsString("carte professionnelle")));
    }
}
