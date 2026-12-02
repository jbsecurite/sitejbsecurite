package fr.jbsecurite.frontoffice.controller.admin;

import fr.jbsecurite.frontoffice.model.JobApplication;
import fr.jbsecurite.frontoffice.model.QuoteRequest;
import fr.jbsecurite.frontoffice.repository.JobApplicationRepository;
import fr.jbsecurite.frontoffice.repository.QuoteRequestRepository;
import fr.jbsecurite.frontoffice.repository.LucieConversationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

/**
 * Back-office « Devis &amp; Alertes » : demandes de devis et candidatures RH
 * (deux onglets), avec leur fiche détaillée.
 */
@Controller
@RequestMapping("/admin/devis")
public class DevisAdminController {

    private final QuoteRequestRepository repository;
    private final LucieConversationRepository lucieRepository;
    private final JobApplicationRepository applicationRepository;

    public DevisAdminController(QuoteRequestRepository repository, LucieConversationRepository lucieRepository,
                                JobApplicationRepository applicationRepository) {
        this.repository = repository;
        this.lucieRepository = lucieRepository;
        this.applicationRepository = applicationRepository;
    }

    @GetMapping
    public String list(@RequestParam(name = "onglet", required = false) String tab, Model model) {
        model.addAttribute("tab", "candidatures".equals(tab) ? "candidatures" : "devis");
        model.addAttribute("quotes", repository.findAllByOrderByCreatedAtDesc());
        model.addAttribute("applications", applicationRepository.findAllByOrderByCreatedAtDesc());
        return "admin/devis";
    }

    /** Ouvrir une demande la marque comme lue (la cloche se met à jour). */
    @GetMapping("/{id}")
    @Transactional
    public String detail(@PathVariable Long id, Model model) {
        QuoteRequest quote = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (quote.isUnread()) {
            quote.setReadAt(Instant.now());
            repository.save(quote);
            // Le compteur de la cloche a été calculé avant l'ouverture : on le corrige.
            QuoteNotificationsAdvice.addTo(model, repository, lucieRepository, applicationRepository);
        }
        model.addAttribute("quote", quote);
        return "admin/devis-detail";
    }

    /** Ouvrir une candidature la marque comme lue. */
    @GetMapping("/candidatures/{id}")
    @Transactional
    public String application(@PathVariable Long id, Model model) {
        JobApplication application = applicationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (application.isUnread()) {
            application.setReadAt(Instant.now());
            applicationRepository.save(application);
            QuoteNotificationsAdvice.addTo(model, repository, lucieRepository, applicationRepository);
        }
        // « application » est réservé par Thymeleaf (contexte du serveur).
        model.addAttribute("candidature", application);
        return "admin/candidature-detail";
    }

    @PostMapping("/tout-lu")
    @Transactional
    public String markAllRead() {
        Instant now = Instant.now();
        repository.findAllByOrderByCreatedAtDesc().stream()
                .filter(QuoteRequest::isUnread)
                .forEach(q -> {
                    q.setReadAt(now);
                    repository.save(q);
                });
        return "redirect:/admin/devis";
    }

    @PostMapping("/candidatures/tout-lu")
    @Transactional
    public String markAllApplicationsRead() {
        Instant now = Instant.now();
        applicationRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(JobApplication::isUnread)
                .forEach(a -> {
                    a.setReadAt(now);
                    applicationRepository.save(a);
                });
        return "redirect:/admin/devis?onglet=candidatures";
    }
}
