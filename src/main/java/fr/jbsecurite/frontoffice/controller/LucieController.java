package fr.jbsecurite.frontoffice.controller;

import fr.jbsecurite.frontoffice.model.ChatMessage;
import fr.jbsecurite.frontoffice.service.LucieAssistant;
import fr.jbsecurite.frontoffice.service.LucieConversationRecorder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.WebUtils;

import jakarta.servlet.http.HttpSession;

/**
 * API du widget Lucie.
 * <ul>
 *   <li>{@code GET /api/lucie/session} : jeton CSRF + questions restantes
 *       (appelé à la première ouverture du chat seulement) ;</li>
 *   <li>{@code POST /api/lucie/messages} : envoie la conversation, renvoie la réponse.</li>
 * </ul>
 * Le nombre de questions est limité par session de navigation
 * ({@code app.lucie.max-questions}) pour maîtriser le coût de l'IA.
 */
@RestController
@RequestMapping("/api/lucie")
public class LucieController {

    private static final Logger log = LoggerFactory.getLogger(LucieController.class);

    static final String QUESTIONS_USED = LucieController.class.getName() + ".questionsUsed";

    /** Nombre maximal de messages transmis à l'assistant (contexte borné). */
    static final int MAX_HISTORY = 12;

    public record MessagesRequest(List<ChatMessage> messages) {
    }

    private final LucieAssistant assistant;
    private final LucieConversationRecorder recorder;
    private final boolean enabled;
    private final int maxQuestions;
    private final int maxMessageLength;

    public LucieController(LucieAssistant assistant,
                           LucieConversationRecorder recorder,
                           @Value("${app.lucie.enabled:true}") boolean enabled,
                           @Value("${app.lucie.max-questions:5}") int maxQuestions,
                           @Value("${app.lucie.max-message-length:500}") int maxMessageLength) {
        this.assistant = assistant;
        this.recorder = recorder;
        this.enabled = enabled;
        this.maxQuestions = maxQuestions;
        this.maxMessageLength = maxMessageLength;
    }

    @GetMapping("/session")
    public ResponseEntity<Map<String, Object>> session(HttpSession session, CsrfToken csrf) {
        if (!enabled) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
        return ResponseEntity.ok(Map.of(
                "csrfHeader", csrf.getHeaderName(),
                "csrfToken", csrf.getToken(),
                "remaining", remaining(session),
                "maxQuestions", maxQuestions,
                "maxLength", maxMessageLength));
    }

    @PostMapping("/messages")
    public ResponseEntity<Map<String, Object>> messages(@RequestBody(required = false) MessagesRequest request,
                                                        HttpSession session) {
        if (!enabled) {
            return error(HttpStatus.SERVICE_UNAVAILABLE, "Lucie est momentanément indisponible.", session);
        }
        List<ChatMessage> conversation = sanitize(request);
        if (conversation == null) {
            return error(HttpStatus.BAD_REQUEST,
                    "Votre message est vide ou trop long (" + maxMessageLength + " caractères maximum).", session);
        }
        synchronized (sessionLock(session)) {
            if (remaining(session) <= 0) {
                return error(HttpStatus.TOO_MANY_REQUESTS,
                        "Vous avez atteint le nombre maximal de questions. Pour aller plus loin, appelez-nous "
                                + "au 09 80 26 55 90 ou écrivez-nous via devis-contact.html.", session);
            }
            String reply;
            List<String> suggestions;
            try {
                LucieAssistant.LucieReply answer = assistant.answer(conversation);
                reply = answer == null ? null : answer.text();
                suggestions = answer == null ? List.of() : answer.suggestions();
            } catch (RuntimeException e) {
                log.warn("Lucie : l'assistant n'a pas pu répondre", e);
                return error(HttpStatus.SERVICE_UNAVAILABLE,
                        "Je rencontre un souci technique. Réessayez dans un instant ou appelez le 09 80 26 55 90.",
                        session);
            }
            if (reply == null || reply.isBlank()) {
                return error(HttpStatus.SERVICE_UNAVAILABLE,
                        "Je n'ai pas pu formuler de réponse. Réessayez dans un instant.", session);
            }
            session.setAttribute(QUESTIONS_USED, used(session) + 1);
            // Alerte au gérant : conversation enregistrée (cloche) + e-mail à la 1re question.
            recorder.record(session, conversation.get(conversation.size() - 1).content(), reply.strip());
            return ResponseEntity.ok(Map.of("reply", reply.strip(), "remaining", remaining(session),
                    "suggestions", suggestions));
        }
    }

    /**
     * Ne garde que des messages valides (rôles user/assistant, non vides),
     * borne l'historique, et exige que le dernier soit une question du
     * visiteur de longueur acceptable. {@code null} si la requête est invalide.
     */
    private List<ChatMessage> sanitize(MessagesRequest request) {
        if (request == null || request.messages() == null) {
            return null;
        }
        List<ChatMessage> clean = new ArrayList<>();
        for (ChatMessage message : request.messages()) {
            if (message == null || message.content() == null || message.content().isBlank()) {
                continue;
            }
            String role = message.role();
            if (!ChatMessage.USER.equals(role) && !ChatMessage.ASSISTANT.equals(role)) {
                continue;
            }
            String content = message.content().strip();
            if (content.length() > 2000) {
                content = content.substring(0, 2000);
            }
            clean.add(new ChatMessage(role, content));
        }
        if (clean.isEmpty()) {
            return null;
        }
        ChatMessage last = clean.get(clean.size() - 1);
        if (!last.isUser() || last.content().length() > maxMessageLength) {
            return null;
        }
        List<ChatMessage> bounded = clean.subList(Math.max(0, clean.size() - MAX_HISTORY), clean.size());
        // Les API d'IA attendent une conversation qui commence par le visiteur.
        int start = 0;
        while (start < bounded.size() && !bounded.get(start).isUser()) {
            start++;
        }
        return List.copyOf(bounded.subList(start, bounded.size()));
    }

    private ResponseEntity<Map<String, Object>> error(HttpStatus status, String message, HttpSession session) {
        return ResponseEntity.status(status).body(Map.of("error", message, "remaining", remaining(session)));
    }

    private int used(HttpSession session) {
        return session.getAttribute(QUESTIONS_USED) instanceof Integer count ? count : 0;
    }

    private int remaining(HttpSession session) {
        return Math.max(0, maxQuestions - used(session));
    }

    private static Object sessionLock(HttpSession session) {
        return WebUtils.getSessionMutex(session);
    }
}
