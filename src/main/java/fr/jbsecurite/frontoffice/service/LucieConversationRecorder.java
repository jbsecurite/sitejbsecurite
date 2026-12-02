package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.model.LucieConversation;
import fr.jbsecurite.frontoffice.repository.LucieConversationRepository;

import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Enregistre chaque échange avec Lucie et alerte le gérant :
 * la cloche du back-office s'allume à chaque nouvelle question, et un e-mail
 * part à la première question de chaque visite (pas un e-mail par question).
 */
@Component
public class LucieConversationRecorder {

    private static final Logger log = LoggerFactory.getLogger(LucieConversationRecorder.class);
    static final String CONVERSATION_ID = LucieConversationRecorder.class.getName() + ".conversationId";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm")
            .withZone(ZoneId.of("Europe/Paris"));

    private final LucieConversationRepository repository;
    private final AdminAlertMailer mailer;

    public LucieConversationRecorder(LucieConversationRepository repository, AdminAlertMailer mailer) {
        this.repository = repository;
        this.mailer = mailer;
    }

    /** Ne bloque jamais la réponse de Lucie : une erreur est seulement journalisée. */
    public void record(HttpSession session, String question, String reply) {
        try {
            Instant now = Instant.now();
            LucieConversation conversation = null;
            if (session.getAttribute(CONVERSATION_ID) instanceof Long id) {
                conversation = repository.findById(id).orElse(null);
            }
            boolean isNew = conversation == null;
            if (isNew) {
                conversation = new LucieConversation();
                conversation.setCreatedAt(now);
                conversation.setFirstQuestion(question.length() > 500 ? question.substring(0, 500) : question);
            }
            conversation.addExchange(question, reply, now);
            LucieConversation saved = repository.save(conversation);
            session.setAttribute(CONVERSATION_ID, saved.getId());
            if (isNew) {
                notifyByMail(saved, question, reply);
            }
        } catch (RuntimeException e) {
            log.error("Lucie : impossible d'enregistrer la conversation", e);
        }
    }

    private void notifyByMail(LucieConversation conversation, String question, String reply) {
        Long id = conversation.getId();
        String body = "Un visiteur vient de poser une question à Lucie sur le site JB Sécurité.\n\n"
                + "Reçue le : " + DATE.format(conversation.getCreatedAt()) + "\n\n"
                + "Visiteur : " + question + "\n"
                + "Lucie : " + reply + "\n\n"
                + "Suivre la conversation dans le back-office : " + mailer.adminUrl() + "/admin/lucie/" + id + "\n";
        String preview = question.length() > 60 ? question.substring(0, 60) + "…" : question;
        mailer.sendAsync("Nouvelle question à Lucie – " + preview, body, null, () -> repository.markEmailSent(id));
    }
}
