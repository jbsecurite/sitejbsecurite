package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.model.JobApplication;
import fr.jbsecurite.frontoffice.repository.JobApplicationRepository;

import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Prévient le gérant par e-mail à chaque nouvelle candidature
 * (envoi en arrière-plan via {@link AdminAlertMailer}, même destinataire que les devis).
 */
@Component
public class JobApplicationMailNotifier {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm")
            .withZone(ZoneId.of("Europe/Paris"));

    private final AdminAlertMailer mailer;
    private final JobApplicationRepository repository;

    public JobApplicationMailNotifier(AdminAlertMailer mailer, JobApplicationRepository repository) {
        this.mailer = mailer;
        this.repository = repository;
    }

    public void notifyAsync(JobApplication application) {
        String subject = "Nouvelle candidature – " + application.getSpecialite() + " – " + application.getNom();
        Long id = application.getId();
        mailer.sendAsync(subject, body(application), application.getEmail(), () ->
                repository.findById(id).ifPresent(saved -> {
                    saved.setEmailSent(true);
                    repository.save(saved);
                }));
    }

    /** Accusé de réception envoyé au candidat (répondre à l'e-mail écrit à l'agence). */
    public void acknowledgeAsync(JobApplication application) {
        if (application.getEmail() == null || application.getEmail().isBlank()) {
            return;
        }
        String subject = "JB Sécurité – Accusé de réception de votre candidature";
        String body = "Bonjour " + application.getNom() + ",\n\n"
                + "Nous accusons bonne réception de votre candidature envoyée le "
                + DATE.format(application.getCreatedAt()) + " pour le poste suivant :\n"
                + "  • Spécialité : " + application.getSpecialite() + "\n"
                + "  • Disponibilités : " + application.getDisponibilites() + "\n\n"
                + "Notre cellule RH étudie votre dossier et vous contactera sous 48 h ouvrées "
                + "au " + application.getTelephone() + ".\n\n"
                + "Pensez à garder votre carte professionnelle CNAPS à jour.\n\n"
                + "Cordialement,\n"
                + "L'équipe JB Sécurité\n";
        mailer.sendToAsync(application.getEmail(), subject, body, mailer.alertRecipient(), null);
    }

    private String body(JobApplication a) {
        return "Une nouvelle candidature vient d'arriver depuis le formulaire RH du site JB Sécurité.\n\n"
                + "Reçue le : " + DATE.format(a.getCreatedAt()) + "\n"
                + "Nom : " + a.getNom() + "\n"
                + "Téléphone : " + a.getTelephone() + "\n"
                + "E-mail : " + a.getEmail() + "\n"
                + "N° carte pro CNAPS : " + a.getCartePro() + "\n"
                + "Spécialité : " + a.getSpecialite() + "\n"
                + "Disponibilités : " + a.getDisponibilites() + "\n\n"
                + "Voir la candidature dans le back-office : " + mailer.adminUrl()
                + "/admin/devis/candidatures/" + a.getId() + "\n";
    }
}
