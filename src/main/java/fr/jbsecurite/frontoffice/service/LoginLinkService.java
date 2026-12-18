package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.model.LoginLink;
import fr.jbsecurite.frontoffice.repository.LoginLinkRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

/**
 * Liens de connexion à l'espace admin (sans mot de passe).
 *
 * <p>Le jeton (32 octets aléatoires) n'existe qu'en mémoire et dans l'e-mail ;
 * la base ne garde que son SHA-256. Un seul lien est actif à la fois, il est
 * valable {@code app.auth.link-ttl-minutes} et ne sert qu'une fois.</p>
 */
@Service
public class LoginLinkService {

    private static final Logger log = LoggerFactory.getLogger(LoginLinkService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter WHEN = DateTimeFormatter
            .ofPattern("EEEE d MMMM yyyy 'à' HH:mm", Locale.FRENCH).withZone(ZoneId.of("Europe/Paris"));
    static final String SUBJECT = "Connexion à l'espace administration JB Sécurité";

    private final LoginLinkRepository repository;
    private final LoginRateLimiter rateLimiter;
    private final LoginMailSender mailSender;
    private final String adminEmail;
    private final Duration ttl;
    private final String publicUrl;

    public LoginLinkService(LoginLinkRepository repository, LoginRateLimiter rateLimiter, LoginMailSender mailSender,
                            @Value("${app.auth.admin-email}") String adminEmail,
                            @Value("${app.auth.link-ttl-minutes:15}") long ttlMinutes,
                            @Value("${app.public-url}") String publicUrl) {
        this.repository = repository;
        this.rateLimiter = rateLimiter;
        this.mailSender = mailSender;
        this.adminEmail = adminEmail.strip();
        this.ttl = Duration.ofMinutes(ttlMinutes);
        this.publicUrl = publicUrl.replaceAll("/+$", "");
    }

    public long ttlMinutes() {
        return ttl.toMinutes();
    }

    /**
     * Demande de lien pour l'adresse saisie. Ne renvoie rien : l'appelant affiche
     * la même confirmation dans tous les cas. Rien n'est écrit ni envoyé si
     * l'adresse n'est pas celle de l'administrateur.
     */
    public void requestLink(String email, String ip, String userAgent) {
        if (!adminEmail.equalsIgnoreCase(email.strip())) {
            log.info("Demande de lien de connexion pour une adresse inconnue (IP {}, navigateur « {} »).", ip, userAgent);
            return;
        }
        if (!rateLimiter.trySend()) {
            log.warn("Demande de lien de connexion refusée : limite d'envois atteinte (IP {}, navigateur « {} »).", ip, userAgent);
            return;
        }
        Instant now = Instant.now();
        String token = issue(now, ip, userAgent);
        mailSender.sendAsync(adminEmail, SUBJECT, mailBody(token, now, ip), mailHtml(token, now, ip));
        log.info("Lien de connexion émis pour l'administrateur (IP {}, navigateur « {} »).", ip, userAgent);
    }

    /** Crée un nouveau lien (les précédents expirent) et renvoie le jeton en clair. */
    String issue(Instant now, String ip, String userAgent) {
        repository.expireActive(now);
        String token = newToken();
        repository.save(new LoginLink(hash(token), now, now.plus(ttl), ip, userAgent));
        return token;
    }

    /** Vrai si le jeton correspond à un lien ni utilisé, ni expiré. Ne le consomme pas. */
    public boolean isValid(String token) {
        if (token == null || token.isBlank() || token.length() > 100) {
            return false;
        }
        Instant now = Instant.now();
        return repository.findByTokenHash(hash(token)).map(link -> link.isUsable(now)).orElse(false);
    }

    /** Consomme le lien : vrai une seule fois, si le lien était encore valable. */
    public boolean consume(String token) {
        if (token == null || token.isBlank() || token.length() > 100) {
            return false;
        }
        return repository.consume(hash(token), Instant.now()) == 1;
    }

    /** Une fois par jour : suppression des liens de plus de 7 jours. */
    @Scheduled(cron = "0 15 4 * * *", zone = "Europe/Paris")
    public void purgeOldLinks() {
        int deleted = repository.deleteCreatedBefore(Instant.now().minus(Duration.ofDays(7)));
        if (deleted > 0) {
            log.info("{} ancien(s) lien(s) de connexion supprimé(s).", deleted);
        }
    }

    String mailBody(String token, Instant now, String ip) {
        String link = publicUrl + "/login/valider?token=" + token;
        return "Bonjour,\n\n"
                + "Une connexion à l'espace administration JB Sécurité a été demandée le "
                + WHEN.format(now) + " (heure de Paris), depuis l'adresse IP " + ip + ".\n\n"
                + "Pour vous connecter, ouvrez ce lien :\n" + link + "\n\n"
                + "Il est valable " + ttl.toMinutes() + " minutes et ne fonctionne qu'une seule fois.\n\n"
                + "Si vous n'êtes pas à l'origine de cette demande, ignorez ce message : "
                + "sans clic sur le lien, personne ne peut se connecter. "
                + "Si vous recevez ce message plusieurs fois sans l'avoir demandé, prévenez le responsable du site.\n\n"
                + "JB Sécurité\n";
    }

    /** Même contenu que {@link #mailBody}, avec un bouton « Cliquez ici pour vous connecter ». */
    String mailHtml(String token, Instant now, String ip) {
        String link = HtmlUtils.htmlEscape(publicUrl + "/login/valider?token=" + token);
        return "<!DOCTYPE html><html lang=\"fr\"><body style=\"margin:0;padding:24px;background:#f4f6f9;"
                + "font-family:Arial,Helvetica,sans-serif;color:#1b2533\">"
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\"><tr><td align=\"center\">"
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"max-width:520px;"
                + "background:#ffffff;border-radius:12px;padding:32px\"><tr><td>"
                + "<h1 style=\"font-size:20px;margin:0 0 16px;color:#0b1f3a\">Connexion à l'espace administration</h1>"
                + "<p style=\"font-size:15px;line-height:1.5;margin:0 0 24px\">Une connexion a été demandée le "
                + HtmlUtils.htmlEscape(WHEN.format(now)) + " (heure de Paris), depuis l'adresse IP "
                + HtmlUtils.htmlEscape(ip) + ".</p>"
                + "<p style=\"text-align:center;margin:0 0 24px\"><a href=\"" + link + "\" style=\"display:inline-block;"
                + "background:#0b1f3a;color:#ffffff;text-decoration:none;font-weight:bold;font-size:16px;"
                + "padding:14px 28px;border-radius:8px\">Cliquez ici pour vous connecter</a></p>"
                + "<p style=\"font-size:13px;line-height:1.5;color:#5b6675;margin:0 0 12px\">Ce lien est valable "
                + ttl.toMinutes() + " minutes et ne fonctionne qu'une seule fois.</p>"
                + "<p style=\"font-size:13px;line-height:1.5;color:#5b6675;margin:0\">Si vous n'êtes pas à l'origine "
                + "de cette demande, ignorez ce message : sans clic sur le lien, personne ne peut se connecter.</p>"
                + "</td></tr></table>"
                + "<p style=\"font-size:12px;color:#8a94a3;margin:16px 0 0\">JB Sécurité</p>"
                + "</td></tr></table></body></html>";
    }

    static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }
}
