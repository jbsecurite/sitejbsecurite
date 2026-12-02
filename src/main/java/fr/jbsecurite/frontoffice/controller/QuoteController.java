package fr.jbsecurite.frontoffice.controller;

import fr.jbsecurite.frontoffice.model.QuoteOptions;
import fr.jbsecurite.frontoffice.model.QuoteRequest;
import fr.jbsecurite.frontoffice.repository.QuoteRequestRepository;
import fr.jbsecurite.frontoffice.service.QuoteMailNotifier;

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
 * Réception du formulaire de devis de la page Devis &amp; Contact : la demande
 * est enregistrée dans la table « devis », la cloche du back-office s'allume
 * et le gérant reçoit un e-mail.
 *
 * Le formulaire est envoyé en AJAX (réponse JSON) ; sans JavaScript, le
 * navigateur est simplement renvoyé sur la page avec ?envoye=1.
 */
@Controller
public class QuoteController {

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern PHONE = Pattern.compile("^[0-9+().\\s-]{6,25}$");
    private static final Pattern DATE = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");
    private static final Pattern TIME = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");

    private final QuoteRequestRepository repository;
    private final QuoteMailNotifier notifier;

    public QuoteController(QuoteRequestRepository repository, QuoteMailNotifier notifier) {
        this.repository = repository;
        this.notifier = notifier;
    }

    @PostMapping("/devis")
    public ResponseEntity<?> submit(@RequestParam(required = false) String mission,
                         @RequestParam(required = false) String urgence,
                         @RequestParam(required = false) String zone,
                         @RequestParam(required = false) String effectif,
                         @RequestParam(name = "date_debut", required = false) String dateDebut,
                         @RequestParam(name = "date_fin", required = false) String dateFin,
                         @RequestParam(name = "heure_debut", required = false) String heureDebut,
                         @RequestParam(name = "heure_fin", required = false) String heureFin,
                         @RequestParam(required = false) String horaires,
                         @RequestParam(required = false) String nom,
                         @RequestParam(required = false) String societe,
                         @RequestParam(required = false) String telephone,
                         @RequestParam(required = false) String email,
                         @RequestParam(required = false) String details,
                         @RequestParam(name = "consentement_rgpd", required = false) String consent,
                         @RequestParam(name = "site_web", required = false) String honeypot,
                         @RequestHeader(name = "X-Requested-With", required = false) String requestedWith) {
        boolean ajax = "fetch".equals(requestedWith);

        // Champ piège invisible : un robot le remplit, un humain jamais.
        if (honeypot != null && !honeypot.isBlank()) {
            return ajax ? ResponseEntity.ok(Map.of("ok", true)) : redirect("/devis-contact.html?envoye=1");
        }

        String error = null;
        String nomV = clean(nom, 120);
        String telV = clean(telephone, 40);
        String emailV = clean(email, 160);
        String dateDebutV = clean(dateDebut, 10);
        String dateFinV = clean(dateFin, 10);
        String heureDebutV = clean(heureDebut, 5);
        String heureFinV = clean(heureFin, 5);
        if (mission == null || urgence == null
                || !QuoteOptions.MISSIONS.containsKey(mission) || !QuoteOptions.URGENCES.containsKey(urgence)) {
            error = "Choix de mission invalide.";
        } else if (dateDebutV == null || !DATE.matcher(dateDebutV).matches()
                || dateFinV == null || !DATE.matcher(dateFinV).matches()) {
            error = "Les dates de début et de fin sont obligatoires.";
        } else if (dateFinV.compareTo(dateDebutV) < 0) {
            error = "La date de fin doit être postérieure ou égale à la date de début.";
        } else if (heureDebutV == null || !TIME.matcher(heureDebutV).matches()
                || heureFinV == null || !TIME.matcher(heureFinV).matches()) {
            error = "Les heures de début et de fin sont obligatoires.";
        } else if (nomV == null) {
            error = "Le nom est obligatoire.";
        } else if (telV == null || !PHONE.matcher(telV).matches()) {
            error = "Le numéro de téléphone est invalide.";
        } else if (emailV == null || !EMAIL.matcher(emailV).matches()) {
            error = "L'adresse e-mail est invalide.";
        } else if (consent == null) {
            error = "Le consentement RGPD est obligatoire.";
        }
        if (error != null) {
            return ajax ? ResponseEntity.badRequest().body(Map.of("ok", false, "error", error))
                    : redirect("/devis-contact.html?erreur=1");
        }

        QuoteRequest quote = new QuoteRequest();
        quote.setCreatedAt(Instant.now());
        quote.setMission(QuoteOptions.MISSIONS.get(mission));
        quote.setUrgence(QuoteOptions.URGENCES.get(urgence));
        quote.setZone(zone != null && QuoteOptions.ZONES.contains(zone) ? zone : null);
        quote.setEffectif(effectif != null && QuoteOptions.EFFECTIFS.contains(effectif) ? effectif : null);
        quote.setDateDebut(dateDebutV);
        quote.setDateFin(dateFinV);
        quote.setHeureDebut(heureDebutV);
        quote.setHeureFin(heureFinV);
        quote.setHoraires(clean(horaires, 120));
        quote.setNom(nomV);
        quote.setSociete(clean(societe, 120));
        quote.setTelephone(telV);
        quote.setEmail(emailV);
        quote.setDetails(clean(details, 3000));
        QuoteRequest saved = repository.save(quote);

        notifier.notifyAsync(saved);

        return ajax ? ResponseEntity.ok(Map.of("ok", true)) : redirect("/devis-contact.html?envoye=1");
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
