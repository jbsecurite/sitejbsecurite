package fr.jbsecurite.frontoffice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Connexion admin : e-mail + mot de passe donnent directement accès au back-office. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:adminlogin;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class AdminLoginTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void passwordAloneOpensTheAdmin() throws Exception {
        MvcResult result = mockMvc.perform(post("/login").with(csrf())
                        .param("email", "admin@jb-securite.fr")
                        .param("password", "ChangeMoiMaintenant2024!"))
                .andExpect(redirectedUrl("/admin/pages"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);

        mockMvc.perform(get("/admin/pages").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mockMvc.perform(post("/login").with(csrf())
                        .param("email", "admin@jb-securite.fr")
                        .param("password", "mauvais"))
                .andExpect(redirectedUrl("/login?error"));
    }
}
