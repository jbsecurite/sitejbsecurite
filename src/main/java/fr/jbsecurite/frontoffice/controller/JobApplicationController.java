package fr.jbsecurite.frontoffice.controller;

import fr.jbsecurite.frontoffice.model.JobApplication;
import fr.jbsecurite.frontoffice.repository.JobApplicationRepository;
import fr.jbsecurite.frontoffice.service.JobApplicationMailNotifier;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import java.net.URI;
import java.time.Instant;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Réception du « Formulaire Express Candidat » (page Notre équipe) : la
 * candidature est enregistrée, la cloche du back-office s'allume et le gérant
 * reçoit un e-mail. Envoi en AJAX (réponse JSON) ; sans JavaScript, retour
 * sur la page avec ?candidature=envoyee.
 */
@Controller
public class JobApplicationController {

    private static final Pattern PHONE = Pattern.compile("^[0-9+().\\s-]{6,25}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final String PAGE = "/notre-equipe.html";

    private final JobApplicationRepository repository;
    private final JobApplicationMailNotifier notifier;

    public JobApplicationController(JobApplicationRepository repository, JobApplicationMailNotifier notifier) {
        this.repository = repository;
        this.notifier = notifier;
    }

    @PostMapping("/candidature")
    public ResponseEntity<?> submit(@RequestParam(required = false) String nom,
                                    @RequestParam(required = false) String telephone,
                                    @RequestParam(required = false) String email,
                                    @RequestParam(name = "carte_pro", required = false) String cartePro,
                                    @RequestParam(required = false) String specialite,
                                    @RequestParam(required = false) String disponibilites,
                                    @RequestParam(name = "site_web", required = false) String honeypot,
                                    @RequestHeader(name = "X-Requested-With", required = false) String requestedWith) {
        boolean ajax = "fetch".equals(requestedWith);

        // Champ piège invisible : un robot le remplit, un humain jamais.
        if (honeypot != null && !honeypot.isBlank()) {
            return ajax ? ResponseEntity.ok(Map.of("ok", true)) : redirect(PAGE + "?candidature=envoyee#postuler");
        }

        String nomV = clean(nom, 120);
        String telV = clean(telephone, 40);
        String carteV = clean(cartePro, 40);
        String specV = clean(specialite, 80);
        String dispoV = clean(disponibilites, 80);
        String emailV = clean(email, 160);
        String error = null;
        if (nomV == null) {
            error = "Le nom est obligatoire.";
        } else if (telV == null || !PHONE.matcher(telV).matches()) {
            error = "Le numéro de téléphone est invalide.";
        } else if (carteV == null) {
            error = "Le numéro de carte professionnelle CNAPS est obligatoire.";
        } else if (specV == null || !JobApplication.SPECIALITES.contains(specV)) {
            error = "Spécialité invalide.";
        } else if (dispoV == null || !JobApplication.DISPONIBILITES.contains(dispoV)) {
            error = "Disponibilités invalides.";
        } else if (emailV == null || !EMAIL.matcher(emailV).matches()) {
            error = "L'adresse e-mail est invalide.";
        }
        if (error != null) {
            return ajax ? ResponseEntity.badRequest().body(Map.of("ok", false, "error", error))
                    : redirect(PAGE + "?candidature=erreur#postuler");
        }

        JobApplication application = new JobApplication();
        application.setCreatedAt(Instant.now());
        application.setNom(nomV);
        application.setTelephone(telV);
        application.setEmail(emailV);
        application.setCartePro(carteV);
        application.setSpecialite(specV);
        application.setDisponibilites(dispoV);
        JobApplication saved = repository.save(application);

        notifier.notifyAsync(saved);
        notifier.acknowledgeAsync(saved);

        return ajax ? ResponseEntity.ok(Map.of("ok", true)) : redirect(PAGE + "?candidature=envoyee#postuler");
    }

    private static ResponseEntity<?> redirect(String location) {
        return ResponseEntity.status(HttpStatus.SEE_OTHER).location(URI.create(location)).build();
    }

    /** Texte nettoyé et tronqué ; null si vide. */
    private static String clean(String value, int max) {
        if (value == null) {
            return null;
        }
        String v = value.strip();
        if (v.isEmpty()) {
            return null;
        }
        return v.length() > max ? v.substring(0, max) : v;
    }
}
