package fr.jbsecurite.frontoffice.controller;

import fr.jbsecurite.frontoffice.model.JobApplication;
import fr.jbsecurite.frontoffice.model.QuoteRequest;
import fr.jbsecurite.frontoffice.repository.JobApplicationRepository;
import fr.jbsecurite.frontoffice.repository.QuoteRequestRepository;
import fr.jbsecurite.frontoffice.model.LucieConversation;
import fr.jbsecurite.frontoffice.repository.LucieConversationRepository;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * État léger des alertes, interrogé toutes les quelques secondes par le back-office
 * pour signaler immédiatement un nouveau devis ou une nouvelle question à Lucie
 * (cloche, compteurs, bandeau, son et notification du navigateur).
 *
 * Placé hors du paquet admin pour ne pas déclencher QuoteNotificationsAdvice à chaque interrogation
 * (l'URL reste sous /admin/** et donc protégée par la connexion).
 */
@RestController
public class NotificationStateController {

    private final QuoteRequestRepository quotes;
    private final LucieConversationRepository lucie;
    private final JobApplicationRepository applications;

    public NotificationStateController(QuoteRequestRepository quotes, LucieConversationRepository lucie,
                                       JobApplicationRepository applications) {
        this.quotes = quotes;
        this.lucie = lucie;
        this.applications = applications;
    }

    @GetMapping("/admin/notifications/etat")
    public ResponseEntity<Map<String, Object>> state() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("unreadQuotes", quotes.countByReadAtIsNull());
        body.put("unreadLucie", lucie.countByReadAtIsNull());

        List<QuoteRequest> latestQuotes = quotes.findTop5ByOrderByCreatedAtDesc();
        if (!latestQuotes.isEmpty()) {
            QuoteRequest q = latestQuotes.get(0);
            Map<String, Object> quote = new LinkedHashMap<>();
            quote.put("id", q.getId());
            quote.put("nom", q.getNom());
            quote.put("societe", q.getSociete());
            quote.put("mission", q.getMission());
            quote.put("urgent", q.isUrgent());
            body.put("latestQuote", quote);
        }

        body.put("unreadApplications", applications.countByReadAtIsNull());
        List<JobApplication> latestApplications = applications.findTop5ByOrderByCreatedAtDesc();
        if (!latestApplications.isEmpty()) {
            JobApplication a = latestApplications.get(0);
            Map<String, Object> application = new LinkedHashMap<>();
            application.put("id", a.getId());
            application.put("nom", a.getNom());
            application.put("specialite", a.getSpecialite());
            body.put("latestApplication", application);
        }

        List<LucieConversation> latestLucie = lucie.findTop5ByOrderByUpdatedAtDesc();
        if (!latestLucie.isEmpty()) {
            LucieConversation c = latestLucie.get(0);
            Map<String, Object> conversation = new LinkedHashMap<>();
            conversation.put("id", c.getId());
            conversation.put("questionCount", c.getQuestionCount());
            conversation.put("firstQuestion", c.getFirstQuestion());
            conversation.put("updatedAt", c.getUpdatedAt() == null ? 0 : c.getUpdatedAt().toEpochMilli());
            body.put("latestLucie", conversation);
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }
}
