package fr.jbsecurite.frontoffice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Envoi des alertes e-mail au gérant (nouveau devis, nouvelle conversation
 * avec Lucie). L'envoi se fait en arrière-plan : le visiteur n'attend jamais
 * le serveur SMTP. Sans serveur configuré (MAIL_HOST vide), rien ne part et
 * c'est signalé dans les logs ; l'alerte reste visible sous la cloche.
 */
@Component
public class AdminAlertMailer {

    private static final Logger log = LoggerFactory.getLogger(AdminAlertMailer.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String to;
    private final String from;
    private final String adminUrl;
    private final String mailHost;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "admin-alert-mail");
        t.setDaemon(true);
        return t;
    });

    public AdminAlertMailer(ObjectProvider<JavaMailSender> mailSender,
                            @Value("${app.devis.notify-email}") String to,
                            @Value("${app.devis.mail-from}") String from,
                            @Value("${app.devis.admin-url}") String adminUrl,
                            @Value("${spring.mail.host:}") String mailHost) {
        this.mailSender = mailSender;
        this.to = to;
        this.from = from;
        this.adminUrl = adminUrl;
        this.mailHost = mailHost;
    }

    /** Adresse publique du back-office, pour les liens cités dans les e-mails. */
    public String adminUrl() {
        return adminUrl;
    }

    /** Boîte qui reçoit les alertes (utilisée comme adresse de réponse des accusés de réception). */
    public String alertRecipient() {
        return to;
    }

    /**
     * Envoie l'alerte en arrière-plan.
     *
     * @param replyTo   adresse du visiteur (peut être null)
     * @param onSuccess exécuté après un envoi réussi (peut être null)
     * @return false si aucun serveur e-mail n'est configuré
     */
    public boolean sendAsync(String subject, String body, String replyTo, Runnable onSuccess) {
        return sendToAsync(to, subject, body, replyTo, onSuccess);
    }

    /** Comme {@link #sendAsync}, mais vers un autre destinataire (ex. accusé de réception au candidat). */
    public boolean sendToAsync(String recipient, String subject, String body, String replyTo, Runnable onSuccess) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null || mailHost == null || mailHost.isBlank()) {
            log.warn("E-mail « {} » : aucun serveur e-mail n'est configuré (MAIL_HOST), pas d'e-mail envoyé.", subject);
            return false;
        }
        executor.submit(() -> {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setTo(recipient);
                if (from != null && !from.isBlank()) {
                    message.setFrom(from);
                }
                if (replyTo != null && !replyTo.isBlank()) {
                    message.setReplyTo(replyTo);
                }
                message.setSubject(subject);
                message.setText(body);
                sender.send(message);
                if (onSuccess != null) {
                    onSuccess.run();
                }
            } catch (Exception e) {
                log.error("Échec de l'envoi de l'alerte e-mail « {} »", subject, e);
            }
        });
        return true;
    }
}
