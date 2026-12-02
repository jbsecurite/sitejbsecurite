package fr.jbsecurite.frontoffice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Connexion en deux étapes : mot de passe, puis code reçu par e-mail. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:twofactor;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class TwoFactorLoginTest {

    private static final String CODE_ATTRIBUTE = "jb.2fa.code";

    @Autowired
    private MockMvc mockMvc;

    private MockHttpSession loginWithPassword() throws Exception {
        MvcResult result = mockMvc.perform(post("/login").with(csrf())
                        .param("email", "admin@jb-securite.fr")
                        .param("password", "ChangeMoiMaintenant2024!"))
                .andExpect(redirectedUrl("/login/code"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(session).isNotNull();
        assertThat(session.getAttribute(CODE_ATTRIBUTE)).asString().matches("\\d{6}");
        return session;
    }

    @Test
    void adminStaysClosedUntilTheEmailCodeIsEntered() throws Exception {
        MockHttpSession session = loginWithPassword();

        mockMvc.perform(get("/admin/pages").session(session))
                .andExpect(redirectedUrl("/login/code"));
        mockMvc.perform(get("/login/code").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("co•••@jbsecurite.fr")));

        String code = (String) session.getAttribute(CODE_ATTRIBUTE);
        String wrong = code.equals("000000") ? "111111" : "000000";
        mockMvc.perform(post("/login/code").session(session).with(csrf()).param("code", wrong))
                .andExpect(redirectedUrl("/login/code"))
                .andExpect(flash().attributeExists("error"));

        mockMvc.perform(post("/login/code").session(session).with(csrf()).param("code", code))
                .andExpect(redirectedUrl("/admin/pages"));
        mockMvc.perform(get("/admin/pages").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void fiveWrongCodesCloseTheSession() throws Exception {
        MockHttpSession session = loginWithPassword();
        String code = (String) session.getAttribute(CODE_ATTRIBUTE);
        String wrong = code.equals("000000") ? "111111" : "000000";
        for (int i = 0; i < 4; i++) {
            mockMvc.perform(post("/login/code").session(session).with(csrf()).param("code", wrong))
                    .andExpect(redirectedUrl("/login/code"));
        }
        mockMvc.perform(post("/login/code").session(session).with(csrf()).param("code", wrong))
                .andExpect(redirectedUrl("/login?locked"));
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void resendIsLimitedToOncePerMinute() throws Exception {
        MockHttpSession session = loginWithPassword();
        mockMvc.perform(post("/login/code/renvoyer").session(session).with(csrf()))
                .andExpect(redirectedUrl("/login/code"))
                .andExpect(flash().attribute("error", containsString("Patientez")));
    }
}
