package fr.jbsecurite.frontoffice.controller.admin;

import fr.jbsecurite.frontoffice.repository.JobApplicationRepository;
import fr.jbsecurite.frontoffice.repository.QuoteRequestRepository;
import fr.jbsecurite.frontoffice.model.LucieConversation;
import fr.jbsecurite.frontoffice.repository.LucieConversationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

/** Back-office : conversations des visiteurs avec Lucie (liste et détail). */
@Controller
@RequestMapping("/admin/lucie")
public class LucieAdminController {

    private final LucieConversationRepository repository;
    private final QuoteRequestRepository quoteRepository;
    private final JobApplicationRepository applicationRepository;

    public LucieAdminController(LucieConversationRepository repository, QuoteRequestRepository quoteRepository,
                                JobApplicationRepository applicationRepository) {
        this.repository = repository;
        this.quoteRepository = quoteRepository;
        this.applicationRepository = applicationRepository;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("conversations", repository.findAllByOrderByUpdatedAtDesc());
        return "admin/lucie";
    }

    /** Ouvrir une conversation la marque comme lue. */
    @GetMapping("/{id}")
    @Transactional
    public String detail(@PathVariable Long id, Model model) {
        LucieConversation conversation = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (conversation.isUnread()) {
            conversation.setReadAt(Instant.now());
            repository.save(conversation);
            QuoteNotificationsAdvice.addTo(model, quoteRepository, repository, applicationRepository);
        }
        model.addAttribute("conversation", conversation);
        return "admin/lucie-detail";
    }

    @PostMapping("/tout-lu")
    @Transactional
    public String markAllRead() {
        Instant now = Instant.now();
        repository.findAllByOrderByUpdatedAtDesc().stream()
                .filter(LucieConversation::isUnread)
                .forEach(c -> {
                    c.setReadAt(now);
                    repository.save(c);
                });
        return "redirect:/admin/lucie";
    }
}
