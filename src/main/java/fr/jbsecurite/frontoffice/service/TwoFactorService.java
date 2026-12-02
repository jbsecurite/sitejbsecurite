package fr.jbsecurite.frontoffice.service;

import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

/**
 * Double authentification par e-mail du back-office.
 *
 * Après un mot de passe correct, la session est marquée « code en attente » :
 * un code à 6 chiffres est envoyé par e-mail et aucune page /admin n'est
 * accessible tant qu'il n'a pas été saisi (voir TwoFactorFilter). Le code est
 * gardé dans la session côté serveur, valable 10 minutes, 5 essais au plus.
 */
@Service
public class TwoFactorService {

    private static final Logger log = LoggerFactory.getLogger(TwoFactorService.class);

    /** Marqueur de session : mot de passe validé, code pas encore saisi. */
    public static final String PENDING = "jb.2fa.pending";
    private static final String CODE = "jb.2fa.code";
    private static final String EXPIRES = "jb.2fa.expires";
    private static final String ATTEMPTS = "jb.2fa.attempts";
    private static final String SENT_AT = "jb.2fa.sentAt";

    public static final int MAX_ATTEMPTS = 5;
    public static final Duration VALIDITY = Duration.ofMinutes(10);
    public static final Duration RESEND_DELAY = Duration.ofSeconds(60);

    public enum Result { OK, WRONG, EXPIRED, LOCKED }

    private final SecureRandom random = new SecureRandom();
    private final ObjectProvider<JavaMailSender> mailSender;
    private final boolean enabled;
    private final String recipient;
    private final String from;
    private final String mailHost;

    public TwoFactorService(ObjectProvider<JavaMailSender> mailSender,
                            @Value("${app.two-factor.enabled:true}") boolean enabled,
                            @Value("${app.two-factor.email}") String recipient,
                            @Value("${app.devis.mail-from:}") String from,
                            @Value("${spring.mail.host:}") String mailHost) {
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.recipient = recipient;
        this.from = from;
        this.mailHost = mailHost;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public static boolean isPending(HttpSession session) {
        return session != null && Boolean.TRUE.equals(session.getAttribute(PENDING));
    }

    /** Adresse affichée sur l'écran de saisie, en partie masquée (jo•••@gmail.com). */
    public String maskedRecipient() {
        int at = recipient.indexOf('@');
        if (at <= 2) {
            return recipient;
        }
        return recipient.substring(0, 2) + "•••" + recipient.substring(at);
    }

    /** Démarre l'étape « code » juste après un mot de passe correct. */
    public void start(HttpSession session) {
        session.setAttribute(PENDING, Boolean.TRUE);
        issue(session);
    }

    /**
     * Envoie un nouveau code (bouton « Renvoyer »). Refusé moins d'une minute
     * après le précédent envoi.
     *
     * @return false si le délai d'attente n'est pas écoulé
     */
    public boolean resend(HttpSession session) {
        Instant sentAt = (Instant) session.getAttribute(SENT_AT);
        if (sentAt != null && Instant.now().isBefore(sentAt.plus(RESEND_DELAY))) {
            return false;
        }
        issue(session);
        return true;
    }

    public Result verify(HttpSession session, String input) {
        String expected = (String) session.getAttribute(CODE);
        Instant expires = (Instant) session.getAttribute(EXPIRES);
        int attempts = session.getAttribute(ATTEMPTS) instanceof Integer i ? i : 0;
        if (expected == null || expires == null || Instant.now().isAfter(expires)) {
            return Result.EXPIRED;
        }
        attempts++;
        session.setAttribute(ATTEMPTS, attempts);
        String typed = input == null ? "" : input.replaceAll("\\s", "");
        boolean match = MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                typed.getBytes(StandardCharsets.UTF_8));
        if (match) {
            clear(session);
            return Result.OK;
        }
        return attempts >= MAX_ATTEMPTS ? Result.LOCKED : Result.WRONG;
    }

    public int remainingAttempts(HttpSession session) {
        int attempts = session.getAttribute(ATTEMPTS) instanceof Integer i ? i : 0;
        return Math.max(0, MAX_ATTEMPTS - attempts);
    }

    private void clear(HttpSession session) {
        session.removeAttribute(PENDING);
        session.removeAttribute(CODE);
        session.removeAttribute(EXPIRES);
        session.removeAttribute(ATTEMPTS);
        session.removeAttribute(SENT_AT);
    }

    private void issue(HttpSession session) {
        String code = String.format("%06d", random.nextInt(1_000_000));
        Instant now = Instant.now();
        session.setAttribute(CODE, code);
        session.setAttribute(EXPIRES, now.plus(VALIDITY));
        session.setAttribute(ATTEMPTS, 0);
        session.setAttribute(SENT_AT, now);
        send(code);
    }

    private void send(String code) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null || mailHost == null || mailHost.isBlank()) {
            // Sans serveur e-mail (développement local), le code n'apparaît que
            // dans la console du serveur, pour ne pas bloquer l'accès.
            log.warn("Double authentification : aucun serveur e-mail configuré (MAIL_HOST). Code de connexion : {}", code);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(recipient);
            if (from != null && !from.isBlank()) {
                message.setFrom(from);
            }
            message.setSubject("JB Sécurité – Votre code de connexion : " + code);
            message.setText("""
                    Bonjour,

                    Voici votre code de connexion au back-office JB Sécurité :

                        %s

                    Il est valable %d minutes et ne peut servir qu'une seule fois.

                    Si vous n'êtes pas à l'origine de cette connexion, quelqu'un connaît
                    votre mot de passe : changez-le au plus vite.
                    """.formatted(code, VALIDITY.toMinutes()));
            sender.send(message);
        } catch (Exception e) {
            log.error("Échec de l'envoi du code de double authentification par e-mail", e);
        }
    }
}
