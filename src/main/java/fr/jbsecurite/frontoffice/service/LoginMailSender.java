package fr.jbsecurite.frontoffice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Envoi de l'e-mail de connexion, en arrière-plan (la page de confirmation
 * s'affiche sans attendre, et dans le même délai quelle que soit l'adresse saisie).
 *
 * <p>Par l'API Resend quand RESEND_API_KEY est renseignée. Sans clé (poste de
 * développement), l'e-mail passe par le serveur SMTP des notifications s'il
 * est configuré. La clé n'apparaît jamais dans les journaux.</p>
 */
@Component
public class LoginMailSender {

    private static final Logger log = LoggerFactory.getLogger(LoginMailSender.class);
    private static final String RESEND_URL = "https://api.resend.com";

    private final String resendApiKey;
    private final String from;
    private final ObjectProvider<JavaMailSender> smtp;
    private final String smtpHost;
    private final RestClient resend;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "login-link-mail");
        t.setDaemon(true);
        return t;
    });

    public LoginMailSender(@Value("${app.mail.resend-api-key:}") String resendApiKey,
                           @Value("${app.mail.from:}") String from,
                           ObjectProvider<JavaMailSender> smtp,
                           @Value("${spring.mail.host:}") String smtpHost) {
        this.resendApiKey = resendApiKey == null ? "" : resendApiKey.strip();
        this.from = from == null ? "" : from.strip();
        this.smtp = smtp;
        this.smtpHost = smtpHost;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(15));
        this.resend = RestClient.builder().baseUrl(RESEND_URL).requestFactory(factory).build();
    }

    /** @param html version HTML (bouton cliquable) ; {@code text} reste la version de secours. */
    public void sendAsync(String to, String subject, String text, String html) {
        executor.submit(() -> send(to, subject, text, html));
    }

    void send(String to, String subject, String text, String html) {
        if (!resendApiKey.isEmpty()) {
            sendWithResend(to, subject, text, html);
        } else if (smtpHost != null && !smtpHost.isBlank() && smtp.getIfAvailable() != null) {
            sendWithSmtp(to, subject, text, html);
        } else {
            log.warn("Lien de connexion non envoyé : ni RESEND_API_KEY ni serveur SMTP configuré.");
        }
    }

    private void sendWithResend(String to, String subject, String text, String html) {
        try {
            resend.post().uri("/emails")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + resendApiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("from", from, "to", List.of(to), "subject", subject, "text", text, "html", html))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Lien de connexion envoyé par Resend.");
        } catch (RestClientResponseException e) {
            String detail = e.getResponseBodyAsString();
            log.warn("Resend a refusé l'e-mail de connexion (HTTP {}) : {}", e.getStatusCode().value(),
                    detail.length() > 300 ? detail.substring(0, 300) : detail);
        } catch (RestClientException e) {
            log.warn("Resend injoignable, lien de connexion non envoyé : {}", e.getClass().getSimpleName());
        }
    }

    private void sendWithSmtp(String to, String subject, String text, String html) {
        try {
            JavaMailSender sender = smtp.getObject();
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(to);
            if (!from.isEmpty()) {
                helper.setFrom(from);
            }
            helper.setSubject(subject);
            helper.setText(text, html);
            sender.send(message);
            log.info("Lien de connexion envoyé par SMTP.");
        } catch (Exception e) {
            log.warn("Échec de l'envoi SMTP du lien de connexion : {}", e.getMessage());
        }
    }
}
