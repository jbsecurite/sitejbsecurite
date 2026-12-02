package fr.jbsecurite.frontoffice.controller.admin;

import fr.jbsecurite.frontoffice.repository.JobApplicationRepository;
import fr.jbsecurite.frontoffice.repository.QuoteRequestRepository;
import fr.jbsecurite.frontoffice.repository.LucieConversationRepository;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Alimente la cloche du back-office sur toutes les pages d'administration :
 * devis, candidatures RH et conversations Lucie non lus, avec les derniers de chaque.
 */
@ControllerAdvice(basePackages = "fr.jbsecurite.frontoffice.controller.admin")
public class QuoteNotificationsAdvice {

    private final QuoteRequestRepository quotes;
    private final LucieConversationRepository lucie;
    private final JobApplicationRepository applications;

    public QuoteNotificationsAdvice(QuoteRequestRepository quotes, LucieConversationRepository lucie,
                                    JobApplicationRepository applications) {
        this.quotes = quotes;
        this.lucie = lucie;
        this.applications = applications;
    }

    @ModelAttribute
    public void notifications(Model model) {
        addTo(model, quotes, lucie, applications);
    }

    /** Aussi appelé après un « marquer comme lu » pour rafraîchir le compteur. */
    static void addTo(Model model, QuoteRequestRepository quotes, LucieConversationRepository lucie,
                      JobApplicationRepository applications) {
        long unreadQuotes = quotes.countByReadAtIsNull();
        long unreadLucie = lucie.countByReadAtIsNull();
        long unreadApplications = applications.countByReadAtIsNull();
        model.addAttribute("unreadQuotes", unreadQuotes);
        model.addAttribute("latestQuotes", quotes.findTop5ByOrderByCreatedAtDesc());
        model.addAttribute("unreadApplications", unreadApplications);
        model.addAttribute("latestApplications", applications.findTop5ByOrderByCreatedAtDesc());
        // Rubrique « Devis & Alertes » : devis + candidatures.
        model.addAttribute("unreadDevisAlerts", unreadQuotes + unreadApplications);
        model.addAttribute("unreadLucie", unreadLucie);
        model.addAttribute("latestLucie", lucie.findTop5ByOrderByUpdatedAtDesc());
        model.addAttribute("unreadAlerts", unreadQuotes + unreadApplications + unreadLucie);
    }
}
