package fr.jbsecurite.frontoffice.seeder;

import fr.jbsecurite.frontoffice.model.ImageSlot;
import fr.jbsecurite.frontoffice.repository.ImageSlotRepository;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Crée les emplacements gérables connus au démarrage, un par un (idempotent
 * par slug) : les bases déjà en service ne sont jamais réinitialisées, mais
 * un nouvel emplacement ajouté dans une mise à jour ultérieure est quand
 * même créé s'il manque encore. currentMedia reste null tant que le gérant
 * n'a rien remplacé depuis /admin/medias : la page d'accueil continue
 * d'afficher la vraie photo d'origine du site (voir ImageSlotService).
 */
@Component
public class ImageSlotSeeder implements ApplicationRunner {

    public static final String ACCUEIL_PRESENTATION_SLUG = "accueil-presentation";
    public static final String ACCUEIL_PRESENTATION_FALLBACK_URL = "/assets/images/agent-client-evenement-prive.webp";
    public static final String ACCUEIL_PRESENTATION_FALLBACK_ALT = "Responsable des opérations JB Sécurité avec un client";
    public static final String ACCUEIL_PRESENTATION_FALLBACK_TITLE = "Direction Opérationnelle";
    public static final String ACCUEIL_PRESENTATION_FALLBACK_TEXT = "JB Sécurité • Siège Amiens";

    public static final String HERO_ACCUEIL_SLUG = "hero-accueil";

    // Hero : photos 2 à 4 du diaporama (la photo 1 est HERO_ACCUEIL_SLUG),
    // les 2 photos de l'animation d'ouverture et la carte sous le logo.
    public static final String HERO_SLIDE_2_SLUG = "hero-diaporama-2";
    public static final String HERO_SLIDE_3_SLUG = "hero-diaporama-3";
    public static final String HERO_SLIDE_4_SLUG = "hero-diaporama-4";
    public static final String HERO_ANIM_1_SLUG = "hero-animation-1";
    public static final String HERO_ANIM_2_SLUG = "hero-animation-2";
    public static final String HERO_CARD_SLUG = "hero-carte-logo";

    public static final String PRESTATION_EVENEMENTIEL_SLUG = "prestation-evenementiel";
    public static final String PRESTATION_EVENEMENTIEL_FALLBACK_URL = "/assets/images/equipe-evenement-barnum.webp";
    public static final String PRESTATION_EVENEMENTIEL_FALLBACK_ALT = "Équipe JB Sécurité lors d'un événement en plein air";

    public static final String PRESTATION_CYNOPHILE_SLUG = "prestation-cynophile";
    public static final String PRESTATION_CYNOPHILE_FALLBACK_URL = "/assets/images/maitre-chien.webp";
    public static final String PRESTATION_CYNOPHILE_FALLBACK_ALT = "Agent maître-chien JB Sécurité avec son chien";

    public static final String PRESTATION_FILTRAGE_SLUG = "prestation-filtrage";
    public static final String PRESTATION_FILTRAGE_FALLBACK_URL = "/assets/images/palpation-discotheque.webp";
    public static final String PRESTATION_FILTRAGE_FALLBACK_ALT = "Agent JB Sécurité réalisant un contrôle d'accès";

    // 4e pôle : Accueil sécurisé & contrôle des accréditations (ancien pôle VIP,
    // retiré faute d'agrément protection physique des personnes). Le slug
    // « prestation-vip » est conservé pour ne pas perdre les photos déjà choisies.
    public static final String PRESTATION_VIP_SLUG = "prestation-vip";
    public static final String PRESTATION_VIP_FALLBACK_URL = "/assets/images/mission-24.webp";
    public static final String PRESTATION_VIP_FALLBACK_ALT = "Agents JB Sécurité au poste d'accueil et de remise des badges";

    // Galerie Opérationnelle (« Nos Agents en Mission ») : 4 vignettes de la page
    // d'accueil. Les replis reprennent exactement les photos historiquement codées
    // en dur dans index.html, pour que le site ne bouge pas tant que le gérant n'a
    // rien remplacé.
    public static final String GALERIE_OP_1_SLUG = "galerie-operationnelle-1";
    public static final String GALERIE_OP_1_FALLBACK_URL = "/assets/images/equipe-entree-etablissement.webp";
    public static final String GALERIE_OP_1_FALLBACK_ALT = "Équipe JB Sécurité à l'entrée d'un établissement";

    public static final String GALERIE_OP_2_SLUG = "galerie-operationnelle-2";
    public static final String GALERIE_OP_2_FALLBACK_URL = "/assets/images/cynophile-duo-porsche.webp";
    public static final String GALERIE_OP_2_FALLBACK_ALT = "Agent maître-chien et protection automobile de prestige";

    public static final String GALERIE_OP_3_SLUG = "galerie-operationnelle-3";
    public static final String GALERIE_OP_3_FALLBACK_URL = "/assets/images/equipe-festival-exterieur.webp";
    public static final String GALERIE_OP_3_FALLBACK_ALT = "Agents JB Sécurité sur rassemblement extérieur";

    public static final String GALERIE_OP_4_SLUG = "galerie-operationnelle-4";
    public static final String GALERIE_OP_4_FALLBACK_URL = "/assets/images/equipe-discotheque.webp";
    public static final String GALERIE_OP_4_FALLBACK_ALT = "Équipe JB Sécurité déployée en salle";

    // Texte d'origine sous chaque vignette, tant que le gérant ne l'a pas réécrit.
    public static final String GALERIE_OP_1_FALLBACK_TEXT = "Posture dissuasive et accueil sécurisé des publics.";
    public static final String GALERIE_OP_2_FALLBACK_TEXT = "Surveillance périmétrique statique lors d'événements privés.";
    public static final String GALERIE_OP_3_FALLBACK_TEXT = "Surveillance continue des accès et liaisons radio permanentes.";
    public static final String GALERIE_OP_4_FALLBACK_TEXT = "Effectifs coordonnés pour salles de spectacles et salons.";

    /** Titres d'origine des vignettes de la Galerie Opérationnelle. */
    public static final String GALERIE_OP_1_FALLBACK_TITLE = "Filtrage en établissement de nuit";
    public static final String GALERIE_OP_2_FALLBACK_TITLE = "Protection de véhicules d'exception";
    public static final String GALERIE_OP_3_FALLBACK_TITLE = "Sécurisation de festival de plein air";
    public static final String GALERIE_OP_4_FALLBACK_TITLE = "Rassemblements & Complexes Culturels";

    // À propos (page Notre Équipe) – Organigramme : photo du poste de commandement
    // et photos des deux unités. Replis = photos historiquement codées en dur.
    public static final String APROPOS_COMMANDEMENT_SLUG = "apropos-commandement";
    public static final String APROPOS_COMMANDEMENT_FALLBACK_URL = "/assets/images/cynophile-duo-porsche.webp";
    public static final String APROPOS_COMMANDEMENT_FALLBACK_ALT = "Superviseur et maître-chien JB Sécurité";

    public static final String APROPOS_UNITE_1_SLUG = "apropos-unite-1";
    public static final String APROPOS_UNITE_1_FALLBACK_URL = "/assets/images/equipe-festival-exterieur.webp";
    public static final String APROPOS_UNITE_1_FALLBACK_ALT = "Brigade d'agents JB Sécurité en uniforme officiel";

    public static final String APROPOS_UNITE_2_SLUG = "apropos-unite-2";
    public static final String APROPOS_UNITE_2_FALLBACK_URL = "/assets/images/equipe-entree-etablissement.webp";
    public static final String APROPOS_UNITE_2_FALLBACK_ALT = "Équipe événementielle et nocturne JB Sécurité";

    // À propos – Mosaïque « Visages du Terrain » : 6 vignettes.
    public static final String APROPOS_MOSAIQUE_1_SLUG = "apropos-mosaique-1";
    public static final String APROPOS_MOSAIQUE_1_FALLBACK_URL = "/assets/images/agent-portrait.webp";
    public static final String APROPOS_MOSAIQUE_1_FALLBACK_ALT = "Agent JB Sécurité en poste";

    public static final String APROPOS_MOSAIQUE_2_SLUG = "apropos-mosaique-2";
    public static final String APROPOS_MOSAIQUE_2_FALLBACK_URL = "/assets/images/agent-soiree.webp";
    public static final String APROPOS_MOSAIQUE_2_FALLBACK_ALT = "Agent JB Sécurité en soirée";

    public static final String APROPOS_MOSAIQUE_3_SLUG = "apropos-mosaique-3";
    public static final String APROPOS_MOSAIQUE_3_FALLBACK_URL = "/assets/images/equipe-banniere.webp";
    public static final String APROPOS_MOSAIQUE_3_FALLBACK_ALT = "Équipe JB Sécurité alignée devant un complexe";

    public static final String APROPOS_MOSAIQUE_4_SLUG = "apropos-mosaique-4";
    public static final String APROPOS_MOSAIQUE_4_FALLBACK_URL = "/assets/images/equipe-discotheque.webp";
    public static final String APROPOS_MOSAIQUE_4_FALLBACK_ALT = "Équipe JB Sécurité en salle";

    public static final String APROPOS_MOSAIQUE_5_SLUG = "apropos-mosaique-5";
    public static final String APROPOS_MOSAIQUE_5_FALLBACK_URL = "/assets/images/agents-nuit-rue.webp";
    public static final String APROPOS_MOSAIQUE_5_FALLBACK_ALT = "Agents JB Sécurité de nuit";

    public static final String APROPOS_MOSAIQUE_6_SLUG = "apropos-mosaique-6";
    public static final String APROPOS_MOSAIQUE_6_FALLBACK_URL = "/assets/images/agent-inauguration.webp";
    public static final String APROPOS_MOSAIQUE_6_FALLBACK_ALT = "Agent lors d'une inauguration";

    // Page Nos Prestations : photos des cartes (Sécurité Événementielle,
    // Maître-Chien, Filtrage & nuit, Accueil & accréditations). Distinctes des
    // emplacements « prestation-* » de la page d'accueil.
    public static final String PAGE_PRESTA_EVENEMENTIEL_SLUG = "nos-prestations-evenementiel";
    public static final String PAGE_PRESTA_EVENEMENTIEL_FALLBACK_URL = "/assets/images/equipe-evenement-barnum.webp";
    public static final String PAGE_PRESTA_EVENEMENTIEL_FALLBACK_ALT = "Équipe JB Sécurité sous un barnum lors d'un événement de plein air";

    public static final String PAGE_PRESTA_CYNOPHILE_SLUG = "nos-prestations-cynophile";
    public static final String PAGE_PRESTA_CYNOPHILE_FALLBACK_URL = "/assets/images/maitre-chien.webp";
    public static final String PAGE_PRESTA_CYNOPHILE_FALLBACK_ALT = "Agent maître-chien JB Sécurité avec son chien muselé";

    public static final String PAGE_PRESTA_FILTRAGE_SLUG = "nos-prestations-filtrage";
    public static final String PAGE_PRESTA_FILTRAGE_FALLBACK_URL = "/assets/images/mission-23.webp";
    public static final String PAGE_PRESTA_FILTRAGE_FALLBACK_ALT = "Binôme JB Sécurité en poste à l'entrée d'un établissement de nuit";

    public static final String PAGE_PRESTA_VIP_SLUG = "nos-prestations-vip";
    public static final String PAGE_PRESTA_VIP_FALLBACK_URL = "/assets/images/mission-25.webp";
    public static final String PAGE_PRESTA_VIP_FALLBACK_ALT = "Agent JB Sécurité contrôlant les accréditations d'un invité";

    // Page Devis & Contact : photo « Agents en Situation Réelle ».
    public static final String CONTACT_AGENTS_SLUG = "contact-agents";
    public static final String CONTACT_AGENTS_FALLBACK_URL = "/assets/images/agents-nuit-rue.webp";
    public static final String CONTACT_AGENTS_FALLBACK_ALT = "Deux agents JB Sécurité en poste de nuit devant un établissement";

    private final ImageSlotRepository repository;

    public ImageSlotSeeder(ImageSlotRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(ApplicationArguments args) {
        seedIfMissing(ACCUEIL_PRESENTATION_SLUG, "Page d'accueil – Photo de présentation");
        seedIfMissing(HERO_ACCUEIL_SLUG, "Page d'accueil – Photo du héros (bannière)");
        seedIfMissing(HERO_SLIDE_2_SLUG, "Hero – Diaporama, photo 2");
        seedIfMissing(HERO_SLIDE_3_SLUG, "Hero – Diaporama, photo 3");
        seedIfMissing(HERO_SLIDE_4_SLUG, "Hero – Diaporama, photo 4");
        seedIfMissing(HERO_ANIM_1_SLUG, "Hero – Animation d'ouverture, photo 1");
        seedIfMissing(HERO_ANIM_2_SLUG, "Hero – Animation d'ouverture, photo 2");
        seedIfMissing(HERO_CARD_SLUG, "Hero – Carte sous le logo");
        seedIfMissing(PRESTATION_EVENEMENTIEL_SLUG, "Pôle – Surveillance Événementielle");
        seedIfMissing(PRESTATION_CYNOPHILE_SLUG, "Pôle – Équipe Cynophile / Maître-Chien");
        seedIfMissing(PRESTATION_FILTRAGE_SLUG, "Pôle – Filtrage & Palpation de Sécurité");
        seedIfMissing(PRESTATION_VIP_SLUG, "Pôle – Accueil Sécurisé & Contrôle des Accréditations");
        seedIfMissing(GALERIE_OP_1_SLUG, "Galerie Opérationnelle – Filtrage en établissement de nuit");
        seedIfMissing(GALERIE_OP_2_SLUG, "Galerie Opérationnelle – Protection de véhicules d'exception");
        seedIfMissing(GALERIE_OP_3_SLUG, "Galerie Opérationnelle – Sécurisation de festival de plein air");
        seedIfMissing(GALERIE_OP_4_SLUG, "Galerie Opérationnelle – Rassemblements & complexes culturels");
        seedIfMissing(APROPOS_COMMANDEMENT_SLUG, "À propos – Poste de commandement");
        seedIfMissing(APROPOS_UNITE_1_SLUG, "À propos – Unité gardiennage & surveillance");
        seedIfMissing(APROPOS_UNITE_2_SLUG, "À propos – Unité événementiel & nocturne");
        seedIfMissing(APROPOS_MOSAIQUE_1_SLUG, "À propos – Mosaïque, photo 1");
        seedIfMissing(APROPOS_MOSAIQUE_2_SLUG, "À propos – Mosaïque, photo 2");
        seedIfMissing(APROPOS_MOSAIQUE_3_SLUG, "À propos – Mosaïque, photo 3");
        seedIfMissing(APROPOS_MOSAIQUE_4_SLUG, "À propos – Mosaïque, photo 4");
        seedIfMissing(APROPOS_MOSAIQUE_5_SLUG, "À propos – Mosaïque, photo 5");
        seedIfMissing(APROPOS_MOSAIQUE_6_SLUG, "À propos – Mosaïque, photo 6");
        seedIfMissing(PAGE_PRESTA_EVENEMENTIEL_SLUG, "Nos Prestations – Sécurité Événementielle & Gestion de Foule");
        seedIfMissing(PAGE_PRESTA_FILTRAGE_SLUG, "Nos Prestations – Filtrage, Nuit & Établissements de Loisirs");
        seedIfMissing(PAGE_PRESTA_VIP_SLUG, "Nos Prestations – Accueil Sécurisé & Contrôle des Accréditations");
        seedIfMissing(PAGE_PRESTA_CYNOPHILE_SLUG, "Nos Prestations – Sécurité Cynophile (Maître-Chien)");
        seedIfMissing(CONTACT_AGENTS_SLUG, "Devis & Contact – Agents en situation réelle");
    }

    private void seedIfMissing(String slug, String label) {
        ImageSlot existing = repository.findBySlug(slug).orElse(null);
        if (existing != null) {
            // Libellé renommé dans une mise à jour : on le reporte, sans toucher à la photo.
            if (!label.equals(existing.getLabel())) {
                existing.setLabel(label);
                repository.save(existing);
            }
            return;
        }

        ImageSlot slot = new ImageSlot();
        slot.setSlug(slug);
        slot.setLabel(label);
        slot.setUpdatedAt(Instant.now());
        repository.save(slot);
    }
}
