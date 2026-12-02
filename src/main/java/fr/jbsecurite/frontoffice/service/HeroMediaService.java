package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.model.ImageSlot;
import fr.jbsecurite.frontoffice.model.MediaAsset;
import fr.jbsecurite.frontoffice.model.SlotImage;
import fr.jbsecurite.frontoffice.repository.ImageSlotRepository;
import fr.jbsecurite.frontoffice.seeder.ImageSlotSeeder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Photos et textes de la carte média du hero (page d'accueil) : les 4 photos
 * du diaporama avec leur catégorie / titre / contexte, les 2 photos de
 * l'animation d'ouverture et la carte affichée sous le logo.
 *
 * Tant que rien n'a été modifié depuis le back-office, chaque élément reprend
 * exactement la photo et le texte d'origine du site.
 */
@Service
public class HeroMediaService {

    /** Contenu d'origine d'une photo du hero. */
    private record Defaults(String slug, String url, String alt, String kicker, String title, String tag) {
    }

    /** Une photo du hero prête à afficher (site public et back-office). */
    public record Slide(int position, Long slotId, Long textSlotId, SlotImage image,
                        String kicker, String title, String tag,
                        boolean customPhoto, String fileName,
                        double cropFocusX, double cropFocusY, double cropZoom) {
    }

    /** Carte affichée sous le logo, à côté du diaporama. */
    public record Card(Long slotId, String title, String text) {
    }

    private static final List<Defaults> SLIDES = List.of(
            new Defaults(ImageSlotSeeder.HERO_ACCUEIL_SLUG,
                    HomeContentPresenter.HERO_IMAGE_SLOT_FALLBACK_URL, HomeContentPresenter.HERO_IMAGE_SLOT_FALLBACK_ALT,
                    "Dispositif Terrain", "Unité de Sécurité Événementielle", "Amiens Métropole"),
            new Defaults(ImageSlotSeeder.HERO_SLIDE_2_SLUG,
                    "/assets/images/equipe-banniere.webp", "Agents JB Sécurité alignés",
                    "Effectifs Qualifiés", "Agents certifiés CNAPS en poste", "Hauts-de-France"),
            new Defaults(ImageSlotSeeder.HERO_SLIDE_3_SLUG,
                    "/assets/images/cynophile-duo-porsche.webp", "Binôme maître-chien JB Sécurité",
                    "Brigade Cynophile", "Binôme maître-chien & surveillance", "Événement privé"),
            new Defaults(ImageSlotSeeder.HERO_SLIDE_4_SLUG,
                    "/assets/images/palpation-discotheque.webp", "Contrôle d'accès en établissement de nuit",
                    "Filtrage & Nuit", "Contrôle d'accès en établissement", "Service de nuit"));

    private static final List<Defaults> ANIMATIONS = List.of(
            new Defaults(ImageSlotSeeder.HERO_ANIM_1_SLUG,
                    "/assets/images/equipe-entree-etablissement.webp", "Équipe JB Sécurité à l'entrée d'un établissement",
                    null, null, null),
            new Defaults(ImageSlotSeeder.HERO_ANIM_2_SLUG,
                    "/assets/images/equipe-scene-festival.webp", "Équipe JB Sécurité devant une scène de festival",
                    null, null, null));

    public static final String CARD_DEFAULT_TITLE = "JB SÉCURITÉ PRIVÉE";
    public static final String CARD_DEFAULT_TEXT = "Permanence de crise et astreinte départementale continue.";

    private final ImageSlotRepository repository;
    private final ImageSlotService imageSlotService;

    public HeroMediaService(ImageSlotRepository repository, ImageSlotService imageSlotService) {
        this.repository = repository;
        this.imageSlotService = imageSlotService;
    }

    /**
     * Les 4 photos du diaporama. La photo 1 vient de l'emplacement choisi dans
     * l'éditeur de pages ({@code firstPhotoSlug}) ; ses textes restent rangés
     * sur l'emplacement « hero-accueil » pour ne jamais écraser ceux d'une autre section.
     */
    public List<Slide> slides(String firstPhotoSlug) {
        List<Slide> slides = new ArrayList<>();
        for (int i = 0; i < SLIDES.size(); i++) {
            Defaults d = SLIDES.get(i);
            String photoSlug = i == 0 && firstPhotoSlug != null && !firstPhotoSlug.isBlank() ? firstPhotoSlug : d.slug();
            slides.add(build(i + 1, photoSlug, d));
        }
        return slides;
    }

    /** Les 2 photos qui s'arrachent de la carte pendant l'animation d'ouverture. */
    public List<Slide> animations() {
        List<Slide> list = new ArrayList<>();
        for (int i = 0; i < ANIMATIONS.size(); i++) {
            Defaults d = ANIMATIONS.get(i);
            list.add(build(i + 1, d.slug(), d));
        }
        return list;
    }

    public Card card() {
        Optional<ImageSlot> slot = repository.findBySlug(ImageSlotSeeder.HERO_CARD_SLUG);
        return new Card(slot.map(ImageSlot::getId).orElse(null),
                slot.map(ImageSlot::getTitle).filter(s -> !s.isBlank()).orElse(CARD_DEFAULT_TITLE),
                slot.map(ImageSlot::getDescription).filter(s -> !s.isBlank()).orElse(CARD_DEFAULT_TEXT));
    }

    /** Enregistre catégorie / titre / contexte d'une photo du diaporama. Renvoie les erreurs éventuelles. */
    public List<String> updateSlideTexts(int position, String kicker, String title, String tag) {
        List<String> errors = new ArrayList<>();
        if (position < 1 || position > SLIDES.size()) {
            errors.add("Photo du diaporama inconnue.");
            return errors;
        }
        String k = clean(kicker);
        String t = clean(title);
        String g = clean(tag);
        check(k, "L'étiquette catégorie", ImageSlot.MAX_SHORT_LENGTH, errors);
        check(t, "Le titre descriptif", ImageSlot.MAX_TITLE_LENGTH, errors);
        check(g, "Le contexte / événement", ImageSlot.MAX_SHORT_LENGTH, errors);
        if (!errors.isEmpty()) {
            return errors;
        }
        Defaults d = SLIDES.get(position - 1);
        ImageSlot slot = repository.findBySlug(d.slug()).orElse(null);
        if (slot == null) {
            errors.add("Emplacement introuvable : redémarrez l'application pour qu'il soit créé.");
            return errors;
        }
        // Revenir mot pour mot au texte d'origine, c'est retrouver l'état « d'origine ».
        slot.setKicker(k.equals(d.kicker()) ? null : k);
        slot.setTitle(t.equals(d.title()) ? null : t);
        slot.setTag(g.equals(d.tag()) ? null : g);
        slot.setUpdatedAt(Instant.now());
        repository.save(slot);
        return errors;
    }

    /** Enregistre le titre et le texte de la carte sous le logo. Renvoie les erreurs éventuelles. */
    public List<String> updateCard(String title, String text) {
        List<String> errors = new ArrayList<>();
        String t = clean(title);
        String x = clean(text);
        check(t, "Le titre de la carte", ImageSlot.MAX_SHORT_LENGTH, errors);
        check(x, "Le texte sous le logo", 160, errors);
        if (!errors.isEmpty()) {
            return errors;
        }
        ImageSlot slot = repository.findBySlug(ImageSlotSeeder.HERO_CARD_SLUG).orElse(null);
        if (slot == null) {
            errors.add("Emplacement introuvable : redémarrez l'application pour qu'il soit créé.");
            return errors;
        }
        slot.setTitle(t.equals(CARD_DEFAULT_TITLE) ? null : t);
        slot.setDescription(x.equals(CARD_DEFAULT_TEXT) ? null : x);
        slot.setUpdatedAt(Instant.now());
        repository.save(slot);
        return errors;
    }

    private Slide build(int position, String photoSlug, Defaults d) {
        SlotImage image = imageSlotService.resolve(photoSlug, d.url(), d.alt());
        Optional<ImageSlot> photoSlot = repository.findBySlug(photoSlug);
        Optional<ImageSlot> textSlot = repository.findBySlug(d.slug());
        MediaAsset media = photoSlot.map(ImageSlot::getCurrentMedia).orElse(null);
        String fileName = media != null ? media.getOriginalFileName() : fileNameOf(image.url());
        return new Slide(position,
                photoSlot.map(ImageSlot::getId).orElse(null),
                textSlot.map(ImageSlot::getId).orElse(null),
                image,
                textSlot.map(ImageSlot::getKicker).filter(s -> !s.isBlank()).orElse(d.kicker()),
                textSlot.map(ImageSlot::getTitle).filter(s -> !s.isBlank()).orElse(d.title()),
                textSlot.map(ImageSlot::getTag).filter(s -> !s.isBlank()).orElse(d.tag()),
                media != null,
                fileName,
                photoSlot.map(ImageSlot::getCropFocusX).orElse(50.0),
                photoSlot.map(ImageSlot::getCropFocusY).orElse(50.0),
                photoSlot.map(ImageSlot::getCropZoom).orElse(1.0));
    }

    private static String clean(String value) {
        return value == null ? "" : value.strip();
    }

    private static void check(String value, String name, int max, List<String> errors) {
        if (value.isEmpty()) {
            errors.add(name + " ne peut pas être vide.");
        } else if (value.length() > max) {
            errors.add(name + " ne doit pas dépasser " + max + " caractères.");
        }
    }

    private static String fileNameOf(String url) {
        if (url == null) {
            return "";
        }
        int slash = url.lastIndexOf('/');
        return slash < 0 ? url : url.substring(slash + 1);
    }
}
