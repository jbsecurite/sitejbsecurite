package fr.jbsecurite.frontoffice;

import fr.jbsecurite.frontoffice.model.LoginLink;
import fr.jbsecurite.frontoffice.repository.LoginLinkRepository;
import fr.jbsecurite.frontoffice.service.LoginMailSender;
import fr.jbsecurite.frontoffice.service.LoginRateLimiter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Connexion à l'admin par lien envoyé par e-mail (sans mot de passe). */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:magiclink;DB_CLOSE_DELAY=-1",
        "app.auth.admin-email=gerant@example.test",
        "app.auth.min-response-ms=0",
        "app.public-url=https://site.example.test/"
})
@AutoConfigureMockMvc
class MagicLinkLoginTest {

    private static final String ADMIN = "gerant@example.test";
    private static final Pattern TOKEN = Pattern.compile("/login/valider\\?token=([A-Za-z0-9_-]+)");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private LoginLinkRepository links;
    @Autowired
    private LoginRateLimiter rateLimiter;
    @MockBean
    private LoginMailSender mailSender;

    @BeforeEach
    void reset() {
        links.deleteAll();
        rateLimiter.reset();
        clearInvocations(mailSender);
    }

    @Test
    void loginPageAsksOnlyForTheEmail() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Recevoir le lien de connexion")))
                .andExpect(content().string(not(containsString("type=\"password\""))))
                .andExpect(content().string(not(containsString(ADMIN))));
    }

    @Test
    void adminWithoutSessionRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void unknownAddressGetsTheSameAnswerAndCreatesNothing() throws Exception {
        mockMvc.perform(post("/login/lien").with(csrf()).with(ip("10.0.1.1")).param("email", "intrus@example.test"))
                .andExpect(redirectedUrl("/login?envoye"));
        assertThat(links.count()).isZero();
        verify(mailSender, never()).sendAsync(anyString(), anyString(), anyString(), anyString());

        mockMvc.perform(post("/login/lien").with(csrf()).with(ip("10.0.1.2")).param("email", "  GERANT@example.test "))
                .andExpect(redirectedUrl("/login?envoye"));
        assertThat(links.count()).isEqualTo(1);
    }

    @Test
    void confirmationTextIsNeutral() throws Exception {
        mockMvc.perform(get("/login").param("envoye", ""))
                .andExpect(content().string(containsString(
                        "Si cette adresse est celle du compte administrateur, un lien de connexion vient d'être envoyé.")));
    }

    @Test
    void onlyTheHashIsStored() throws Exception {
        String token = requestToken("10.0.2.1");
        LoginLink stored = links.findAll().get(0);
        assertThat(links.findByTokenHash(sha256(token))).isPresent();
        assertThat(stored.toString()).doesNotContain(token);
        assertThat(links.findByTokenHash(token)).isEmpty();
    }

    @Test
    void getNeitherSignsInNorConsumesTheToken() throws Exception {
        String token = requestToken("10.0.3.1");
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(get("/login/valider").param("token", token).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Accéder à l'espace admin")));
        mockMvc.perform(get("/admin").session(session))
                .andExpect(redirectedUrlPattern("**/login"));
        assertThat(links.findByTokenHash(sha256(token)).orElseThrow().getUsedAt()).isNull();
    }

    @Test
    void validPostOpensTheAdminWithANewSessionIdAndOnlyOnce() throws Exception {
        String token = requestToken("10.0.4.1");
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(get("/login/valider").param("token", token).session(session));
        String before = session.getId();

        MvcResult result = mockMvc.perform(post("/login/valider").with(csrf()).param("token", token).session(session))
                .andExpect(redirectedUrl("/admin"))
                .andReturn();
        MockHttpSession signedIn = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(signedIn.getId()).isNotEqualTo(before);

        mockMvc.perform(get("/admin").session(signedIn)).andExpect(status().isOk());

        // Un lien ne sert qu'une fois.
        mockMvc.perform(post("/login/valider").with(csrf()).param("token", token))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Ce lien n'est plus valable")));
    }

    @Test
    void expiredTokenIsRefused() throws Exception {
        String token = "jeton-expire-pour-le-test";
        Instant now = Instant.now();
        links.save(new LoginLink(sha256(token), now.minus(Duration.ofMinutes(20)),
                now.minus(Duration.ofMinutes(5)), "10.0.5.1", "test"));

        mockMvc.perform(get("/login/valider").param("token", token))
                .andExpect(content().string(containsString("Ce lien n'est plus valable")));
        mockMvc.perform(post("/login/valider").with(csrf()).param("token", token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownTokenIsRefused() throws Exception {
        mockMvc.perform(get("/login/valider").param("token", "inconnu"))
                .andExpect(content().string(containsString("Ce lien n'est plus valable")));
        mockMvc.perform(post("/login/valider").with(csrf()).param("token", "inconnu"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void newLinkInvalidatesThePreviousOne() throws Exception {
        String first = requestToken("10.0.6.1");
        String second = requestToken("10.0.6.1");
        mockMvc.perform(post("/login/valider").with(csrf()).param("token", first))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/login/valider").with(csrf()).param("token", second))
                .andExpect(redirectedUrl("/admin"));
    }

    @Test
    void tooManyRequestsFromOneIpGet429() throws Exception {
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/login/lien").with(csrf()).with(ip("10.0.7.1")).param("email", "x" + i + "@example.test"))
                    .andExpect(redirectedUrl("/login?envoye"));
        }
        mockMvc.perform(post("/login/lien").with(csrf()).with(ip("10.0.7.1")).param("email", ADMIN))
                .andExpect(status().isTooManyRequests())
                .andExpect(content().string(containsString("Trop de demandes")));
        assertThat(links.count()).isZero();
    }

    @Test
    void atMostThreeEmailsPerWindowWithoutChangingTheAnswer() throws Exception {
        for (int i = 0; i < 4; i++) {
            mockMvc.perform(post("/login/lien").with(csrf()).with(ip("10.0.8." + i)).param("email", ADMIN))
                    .andExpect(redirectedUrl("/login?envoye"));
        }
        verify(mailSender, times(3)).sendAsync(eq(ADMIN), anyString(), anyString(), anyString());
    }

    private String requestToken(String ip) throws Exception {
        clearInvocations(mailSender);
        mockMvc.perform(post("/login/lien").with(csrf()).with(ip(ip)).param("email", ADMIN))
                .andExpect(redirectedUrl("/login?envoye"));
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> html = ArgumentCaptor.forClass(String.class);
        verify(mailSender).sendAsync(eq(ADMIN), anyString(), body.capture(), html.capture());
        assertThat(body.getValue()).contains("https://site.example.test/login/valider?token=");
        assertThat(html.getValue()).contains("Cliquez ici pour vous connecter")
                .contains("href=\"https://site.example.test/login/valider?token=");
        Matcher m = TOKEN.matcher(body.getValue());
        assertThat(m.find()).isTrue();
        return m.group(1);
    }

    private static RequestPostProcessor ip(String address) {
        return request -> {
            request.setRemoteAddr(address);
            return request;
        };
    }

    private static String sha256(String value) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
    }
}
