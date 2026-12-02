package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.model.QuoteRequest;
import fr.jbsecurite.frontoffice.repository.QuoteRequestRepository;

import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Prévient le gérant par e-mail à chaque nouvelle demande de devis
 * (envoi en arrière-plan via {@link AdminAlertMailer}).
 */
@Component
public class QuoteMailNotifier {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm")
            .withZone(ZoneId.of("Europe/Paris"));

    private final AdminAlertMailer mailer;
    private final QuoteRequestRepository repository;

    public QuoteMailNotifier(AdminAlertMailer mailer, QuoteRequestRepository repository) {
        this.mailer = mailer;
        this.repository = repository;
    }

    public void notifyAsync(QuoteRequest quote) {
        String subject = (quote.isUrgent() ? "[URGENT] " : "") + "Nouvelle demande de devis – "
                + quote.getMission() + " – " + quote.getNom();
        Long id = quote.getId();
        mailer.sendAsync(subject, body(quote), quote.getEmail(), () ->
                repository.findById(id).ifPresent(saved -> {
                    saved.setEmailSent(true);
                    repository.save(saved);
                }));
    }

    private String body(QuoteRequest q) {
        StringBuilder sb = new StringBuilder();
        sb.append("Une nouvelle demande de devis vient d'arriver sur le site JB Sécurité.\n\n");
        line(sb, "Reçue le", DATE.format(q.getCreatedAt()));
        line(sb, "Mission", q.getMission());
        line(sb, "Échéance", q.getUrgence());
        line(sb, "Zone", q.getZone());
        line(sb, "Effectif", q.getEffectif());
        line(sb, "Date de début", q.getDateDebut());
        line(sb, "Date de fin", q.getDateFin());
        line(sb, "Heure de début", q.getHeureDebut());
        line(sb, "Heure de fin", q.getHeureFin());
        line(sb, "Horaires", q.getHoraires());
        sb.append('\n');
        line(sb, "Nom", q.getNom());
        line(sb, "Société", q.getSociete());
        line(sb, "Téléphone", q.getTelephone());
        line(sb, "E-mail", q.getEmail());
        if (q.getDetails() != null && !q.getDetails().isBlank()) {
            sb.append("\nBesoins spécifiques :\n").append(q.getDetails()).append('\n');
        }
        sb.append("\nVoir la demande dans le back-office : ").append(mailer.adminUrl())
                .append("/admin/devis/").append(q.getId()).append('\n');
        sb.append("Répondre à cet e-mail écrit directement au client.\n");
        return sb.toString();
    }

    private static void line(StringBuilder sb, String label, String value) {
        if (value != null && !value.isBlank()) {
            sb.append(label).append(" : ").append(value).append('\n');
        }
    }
}
