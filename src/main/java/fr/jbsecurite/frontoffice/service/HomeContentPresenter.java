package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.model.HomeContent;
import fr.jbsecurite.frontoffice.model.ServiceCard;
import fr.jbsecurite.frontoffice.model.ServiceOffer;
import fr.jbsecurite.frontoffice.model.Testimonial;

import fr.jbsecurite.frontoffice.seeder.ImageSlotSeeder;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

import java.util.Comparator;
import java.util.Map;

/**
 * Transforme un HomeContent (brouillon ou publié) en attributs de modèle
 * directement consommables par templates/index.html — utilisé à la fois par
 * la page publique (contenu PUBLISHED) et par l'aperçu admin (contenu DRAFT),
 * pour qu'elles rendent exactement de la même façon.
 */
@Component
public class HomeContentPresenter {

    public static final String HERO_IMAGE_SLOT_FALLBACK_URL = "/assets/images/equipe-evenement-barnum.webp";
    public static final String HERO_IMAGE_SLOT_FALLBACK_ALT = "Équipe JB Sécurité sous un barnum lors d'un événement";

    // Repli (vraie photo d'origine) pour les 4 pôles connus dès la sortie de boîte.
    // Un pôle ajouté depuis l'admin, sans emplacement connu ici, s'affiche sans photo (icône seule).
    private static final Map<String, String[]> SERVICE_IMAGE_FALLBACKS = Map.of(
            ImageSlotSeeder.PRESTATION_EVENEMENTIEL_SLUG,
            new String[]{ImageSlotSeeder.PRESTATION_EVENEMENTIEL_FALLBACK_URL, ImageSlotSeeder.PRESTATION_EVENEMENTIEL_FALLBACK_ALT},
            ImageSlotSeeder.PRESTATION_CYNOPHILE_SLUG,
            new String[]{ImageSlotSeeder.PRESTATION_CYNOPHILE_FALLBACK_URL, ImageSlotSeeder.PRESTATION_CYNOPHILE_FALLBACK_ALT},
            ImageSlotSeeder.PRESTATION_FILTRAGE_SLUG,
            new String[]{ImageSlotSeeder.PRESTATION_FILTRAGE_FALLBACK_URL, ImageSlotSeeder.PRESTATION_FILTRAGE_FALLBACK_ALT},
            ImageSlotSeeder.PRESTATION_VIP_SLUG,
            new String[]{ImageSlotSeeder.PRESTATION_VIP_FALLBACK_URL, ImageSlotSeeder.PRESTATION_VIP_FALLBACK_ALT}
    );

    // Vidéo en boucle affichée dans la carte du pôle (la photo du pôle sert d'affiche
    // pendant le chargement). Fichiers placés dans static/assets/videos/.
    // (La vidéo « accompagnement-vip.mp4 » n'est plus utilisée : pôle VIP retiré.)
    private static final Map<String, String> SERVICE_VIDEOS = Map.of();

    private final ImageSlotService imageSlotService;
    private final PartnerService partnerService;
    private final HeroMediaService heroMediaService;
    private final GoogleReviewsService googleReviewsService;

    public HomeContentPresenter(ImageSlotService imageSlotService, PartnerService partnerService,
                                HeroMediaService heroMediaService, GoogleReviewsService googleReviewsService) {
        this.imageSlotService = imageSlotService;
        this.partnerService = partnerService;
        this.heroMediaService = heroMediaService;
        this.googleReviewsService = googleReviewsService;
    }

    public void populateModel(Model model, HomeContent content) {
        model.addAttribute("hero", content.hero());
        model.addAttribute("heroImage", imageSlotService.resolve(
                content.hero().heroImageSlot(), HERO_IMAGE_SLOT_FALLBACK_URL, HERO_IMAGE_SLOT_FALLBACK_ALT));
        // Carte média du hero : diaporama, animation d'ouverture et carte sous le logo,
        // gérés depuis /admin/medias/hero.
        model.addAttribute("heroSlides", heroMediaService.slides(content.hero().heroImageSlot()));
        model.addAttribute("heroAnimations", heroMediaService.animations());
        model.addAttribute("heroCard", heroMediaService.card());
        model.addAttribute("metrics", content.metrics());
        model.addAttribute("services", content.services().stream()
                .filter(ServiceOffer::visible)
                .sorted(Comparator.comparingInt(ServiceOffer::position))
                .map(this::toCard)
                .toList());
        // Galerie Opérationnelle (« Nos Agents en Mission ») : 4 vignettes gérables
        // depuis /admin/medias/galerie-operationnelle. Tant qu'aucune n'a été
        // remplacée, le repli rend exactement les photos d'origine du site.
        model.addAttribute("opImage1", imageSlotService.resolve(ImageSlotSeeder.GALERIE_OP_1_SLUG,
                ImageSlotSeeder.GALERIE_OP_1_FALLBACK_URL, ImageSlotSeeder.GALERIE_OP_1_FALLBACK_ALT));
        model.addAttribute("opImage2", imageSlotService.resolve(ImageSlotSeeder.GALERIE_OP_2_SLUG,
                ImageSlotSeeder.GALERIE_OP_2_FALLBACK_URL, ImageSlotSeeder.GALERIE_OP_2_FALLBACK_ALT));
        model.addAttribute("opImage3", imageSlotService.resolve(ImageSlotSeeder.GALERIE_OP_3_SLUG,
                ImageSlotSeeder.GALERIE_OP_3_FALLBACK_URL, ImageSlotSeeder.GALERIE_OP_3_FALLBACK_ALT));
        model.addAttribute("opImage4", imageSlotService.resolve(ImageSlotSeeder.GALERIE_OP_4_SLUG,
                ImageSlotSeeder.GALERIE_OP_4_FALLBACK_URL, ImageSlotSeeder.GALERIE_OP_4_FALLBACK_ALT));
        // Texte sous chaque vignette, modifiable depuis la même fenêtre que la photo.
        model.addAttribute("opText1", imageSlotService.text(ImageSlotSeeder.GALERIE_OP_1_SLUG, ImageSlotSeeder.GALERIE_OP_1_FALLBACK_TEXT));
        model.addAttribute("opText2", imageSlotService.text(ImageSlotSeeder.GALERIE_OP_2_SLUG, ImageSlotSeeder.GALERIE_OP_2_FALLBACK_TEXT));
        model.addAttribute("opText3", imageSlotService.text(ImageSlotSeeder.GALERIE_OP_3_SLUG, ImageSlotSeeder.GALERIE_OP_3_FALLBACK_TEXT));
        model.addAttribute("opText4", imageSlotService.text(ImageSlotSeeder.GALERIE_OP_4_SLUG, ImageSlotSeeder.GALERIE_OP_4_FALLBACK_TEXT));
        model.addAttribute("opTitle1", imageSlotService.title(ImageSlotSeeder.GALERIE_OP_1_SLUG, ImageSlotSeeder.GALERIE_OP_1_FALLBACK_TITLE));
        model.addAttribute("opTitle2", imageSlotService.title(ImageSlotSeeder.GALERIE_OP_2_SLUG, ImageSlotSeeder.GALERIE_OP_2_FALLBACK_TITLE));
        model.addAttribute("opTitle3", imageSlotService.title(ImageSlotSeeder.GALERIE_OP_3_SLUG, ImageSlotSeeder.GALERIE_OP_3_FALLBACK_TITLE));
        model.addAttribute("opTitle4", imageSlotService.title(ImageSlotSeeder.GALERIE_OP_4_SLUG, ImageSlotSeeder.GALERIE_OP_4_FALLBACK_TITLE));
        // « Engagement Institutionnel & Rigueur » : légende sous la photo de présentation,
        // modifiable depuis /admin/medias/engagement.
        model.addAttribute("presentationTitle", imageSlotService.title(ImageSlotSeeder.ACCUEIL_PRESENTATION_SLUG, ImageSlotSeeder.ACCUEIL_PRESENTATION_FALLBACK_TITLE));
        model.addAttribute("presentationText", imageSlotService.text(ImageSlotSeeder.ACCUEIL_PRESENTATION_SLUG, ImageSlotSeeder.ACCUEIL_PRESENTATION_FALLBACK_TEXT));
        // Bandeau « Ils nous font confiance » : géré depuis /admin/medias/partenaires.
        // Liste vide = section absente de la page, l'accueil reste tel quel.
        model.addAttribute("partners", partnerService.findAllForDisplay());
        model.addAttribute("testimonials", content.testimonials().stream()
                .filter(Testimonial::published)
                .sorted(Comparator.comparingInt(Testimonial::position))
                .toList());
        // Avis Google Business : prioritaires sur les témoignages de l'admin
        // dès que l'API Places est configurée et renvoie des avis.
        model.addAttribute("googleReviews", googleReviewsService.reviews());
    }

    private ServiceCard toCard(ServiceOffer offer) {
        String[] fallback = SERVICE_IMAGE_FALLBACKS.get(offer.imageSlot());
        var image = offer.imageSlot() == null
                ? null
                : imageSlotService.resolve(offer.imageSlot(),
                        fallback != null ? fallback[0] : null,
                        fallback != null ? fallback[1] : null);
        // La vidéo n'est que le visuel par défaut : dès qu'une photo est choisie
        // pour ce pôle depuis l'admin, c'est cette photo qui s'affiche.
        String video = image == null || !image.isFallback() ? null : SERVICE_VIDEOS.get(offer.imageSlot());
        return new ServiceCard(offer.icon(), offer.title(), offer.description(), image, video);
    }
}
