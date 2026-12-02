package fr.jbsecurite.frontoffice.controller.admin;

import fr.jbsecurite.frontoffice.model.Hero;
import fr.jbsecurite.frontoffice.model.ImageSlot;
import fr.jbsecurite.frontoffice.model.MediaAsset;
import fr.jbsecurite.frontoffice.model.MediaCrop;
import fr.jbsecurite.frontoffice.repository.ImageSlotRepository;
import fr.jbsecurite.frontoffice.repository.MediaAssetRepository;
import fr.jbsecurite.frontoffice.seeder.ImageSlotSeeder;
import fr.jbsecurite.frontoffice.service.ImageSlotService;

import fr.jbsecurite.frontoffice.service.HeroMediaService;
import fr.jbsecurite.frontoffice.service.HomeContentPresenter;
import fr.jbsecurite.frontoffice.service.PageContentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Les trois écrans « par section du site » de la médiathèque : Section Hero,
 * Galerie Opérationnelle et Expertises Métiers. Chacun ne montre que les
 * emplacements d'images (ImageSlot) de la section concernée, avec la photo
 * actuellement affichée en ligne et de quoi la remplacer.
 *
 * La quatrième entrée du sous-menu, « Galerie Photo », reste la médiathèque
 * complète servie par {@link MediaAdminController} sur /admin/medias.
 */
@Controller
@RequestMapping("/admin/medias")
public class MediaSectionsAdminController {

    /** Un emplacement prêt à être affiché par le template. */
    public record SlotView(Long id, String slug, String label, String imageUrl,
                            String altText, boolean usingDefault, Instant updatedAt,
                            Long mediaId, String cropStyle, String fileName, Long sizeKb,
                            double cropFocusX, double cropFocusY, double cropZoom,
                            String title, String description) {
    }

    /** D'où vient le texte affiché sous la photo sur le site. */
    private enum TextSource {
        /** Pas de texte modifiable ici (Section Hero). */
        NONE,
        /** Texte porté par l'emplacement lui-même (Galerie Opérationnelle). */
        SLOT,
        /** Description du pôle qui utilise l'emplacement (Expertises Métiers). */
        SERVICE
    }

    /** Une photo de la médiathèque, proposée dans le sélecteur « image existante ». */
    public record LibraryOption(Long id, String label, String url) {
    }

    /** Les sections gérables, avec leur libellé, leur URL et leurs emplacements. */
    private enum Section {
        HERO("hero", "medias-hero", "Section Hero",
                "Bannière d'accueil",
                "La première chose que voit un visiteur : la photographie du héros de la page d'accueil.",
                "16 / 9",
                TextSource.NONE,
                List.of(ImageSlotSeeder.HERO_ACCUEIL_SLUG,
                        ImageSlotSeeder.HERO_SLIDE_2_SLUG,
                        ImageSlotSeeder.HERO_SLIDE_3_SLUG,
                        ImageSlotSeeder.HERO_SLIDE_4_SLUG,
                        ImageSlotSeeder.HERO_ANIM_1_SLUG,
                        ImageSlotSeeder.HERO_ANIM_2_SLUG)),
        ENGAGEMENT("engagement", "medias-engagement", "Engagement Institutionnel & Rigueur",
                "« Présentation » de la page d'accueil",
                "La photo qui accompagne le bloc « Engagement Institutionnel & Rigueur » de la page d'accueil. Cliquez sur la vignette pour modifier sa photo, son cadrage, son titre et sa légende.",
                "23 / 16",
                TextSource.SLOT,
                List.of(ImageSlotSeeder.ACCUEIL_PRESENTATION_SLUG)),
        GALERIE_OP("galerie-operationnelle", "medias-galerie-op", "Galerie Opérationnelle",
                "« Nos Agents en Mission »",
                "Les quatre vignettes de la bande « Nos Agents en Mission » de la page d'accueil. Cliquez sur une vignette pour modifier sa photo, son cadrage et son texte.",
                "9 / 10",
                TextSource.SLOT,
                List.of(
                        ImageSlotSeeder.GALERIE_OP_1_SLUG,
                        ImageSlotSeeder.GALERIE_OP_2_SLUG,
                        ImageSlotSeeder.GALERIE_OP_3_SLUG,
                        ImageSlotSeeder.GALERIE_OP_4_SLUG)),
        EXPERTISES("expertises", "medias-expertises", "Expertises Métiers",
                "« Nos Pôles d'Intervention »",
                "Une photographie par pôle d'intervention. Cliquez sur une vignette pour modifier sa photo, son cadrage et son titre et sa description.",
                "4 / 3",
                TextSource.SERVICE,
                List.of(
                        ImageSlotSeeder.PRESTATION_EVENEMENTIEL_SLUG,
                        ImageSlotSeeder.PRESTATION_CYNOPHILE_SLUG,
                        ImageSlotSeeder.PRESTATION_FILTRAGE_SLUG,
                        ImageSlotSeeder.PRESTATION_VIP_SLUG)),
        APROPOS_ORGANIGRAMME("apropos-organigramme", "medias-apropos-organigramme", "Organigramme",
                "« Structure Hiérarchique & Compétences » de la page À propos",
                "La photo du poste de commandement et celles des deux unités de la page À propos. Cliquez sur une vignette pour modifier sa photo et son cadrage.",
                "4 / 3",
                TextSource.NONE,
                List.of(
                        ImageSlotSeeder.APROPOS_COMMANDEMENT_SLUG,
                        ImageSlotSeeder.APROPOS_UNITE_1_SLUG,
                        ImageSlotSeeder.APROPOS_UNITE_2_SLUG)),
        APROPOS_MOSAIQUE("apropos-mosaique", "medias-apropos-mosaique", "Visages du Terrain",
                "Mosaïque de la page À propos",
                "Les six photos de la mosaïque « Visages du Terrain ». Cliquez sur une vignette pour modifier sa photo et son cadrage (les légendes se modifient dans l'Éditeur Front-End).",
                "1 / 1",
                TextSource.NONE,
                List.of(
                        ImageSlotSeeder.APROPOS_MOSAIQUE_1_SLUG,
                        ImageSlotSeeder.APROPOS_MOSAIQUE_2_SLUG,
                        ImageSlotSeeder.APROPOS_MOSAIQUE_3_SLUG,
                        ImageSlotSeeder.APROPOS_MOSAIQUE_4_SLUG,
                        ImageSlotSeeder.APROPOS_MOSAIQUE_5_SLUG,
                        ImageSlotSeeder.APROPOS_MOSAIQUE_6_SLUG)),
        PRESTA_EVENEMENTIEL("prestations-evenementiel", "medias-prestations-evenementiel", "Sécurité Événementielle",
                "Page Nos Prestations",
                "La grande photo de la carte « Sécurité Événementielle & Gestion de Foule ». Cliquez sur la vignette pour modifier sa photo et son cadrage.",
                "3 / 2",
                TextSource.NONE,
                List.of(ImageSlotSeeder.PAGE_PRESTA_EVENEMENTIEL_SLUG)),
        PRESTA_GARDIENNAGE("prestations-gardiennage", "medias-prestations-gardiennage", "Gardiennage & Surveillance",
                "Page Nos Prestations",
                "Les photos des cartes « Filtrage, Nuit & Établissements de Loisirs » et « Accueil Sécurisé & Contrôle des Accréditations ». La carte « Gardiennage & Surveillance Fixe » n'a pas de photo.",
                "11 / 15",
                TextSource.NONE,
                List.of(
                        ImageSlotSeeder.PAGE_PRESTA_FILTRAGE_SLUG,
                        ImageSlotSeeder.PAGE_PRESTA_VIP_SLUG)),
        PRESTA_CYNOPHILE("prestations-maitre-chien", "medias-prestations-maitre-chien", "Maître-Chien",
                "Page Nos Prestations",
                "La photo de la carte « Sécurité Cynophile (Maître-Chien) ». Cliquez sur la vignette pour modifier sa photo et son cadrage.",
                "11 / 15",
                TextSource.NONE,
                List.of(ImageSlotSeeder.PAGE_PRESTA_CYNOPHILE_SLUG)),
        CONTACT_AGENTS("contact-agents", "medias-contact-agents", "Agents en Situation Réelle",
                "Page Devis & Contact",
                "La photo du bloc « Agents en Situation Réelle » de la page Devis & Contact (sa légende se modifie dans l'Éditeur Front-End).",
                "7 / 5",
                TextSource.NONE,
                List.of(ImageSlotSeeder.CONTACT_AGENTS_SLUG));

        final String path;
        final String activeKey;
        final String title;
        final String subtitle;
        final String intro;
        /** Format exact de la vignette publique, pour que le cadre de l'admin ait la même forme. */
        final String cropRatio;
        final TextSource textSource;
        final List<String> slugs;

        Section(String path, String activeKey, String title, String subtitle, String intro,
                String cropRatio, TextSource textSource, List<String> slugs) {
            this.path = path;
            this.activeKey = activeKey;
            this.title = title;
            this.subtitle = subtitle;
            this.intro = intro;
            this.cropRatio = cropRatio;
            this.textSource = textSource;
            this.slugs = slugs;
        }

        static Section ofSlug(String slug) {
            for (Section section : values()) {
                if (section.slugs.contains(slug)) {
                    return section;
                }
            }
            return null;
        }

        static Section fromPath(String path) {
            for (Section section : values()) {
                if (section.path.equals(path)) {
                    return section;
                }
            }
            return null;
        }
    }

    /** Photo réelle d'origine de chaque emplacement : {url, texte alternatif}. */
    private static final Map<String, String[]> FALLBACKS = buildFallbacks();

    private static Map<String, String[]> buildFallbacks() {
        Map<String, String[]> map = new LinkedHashMap<>();
        map.put(ImageSlotSeeder.HERO_ACCUEIL_SLUG,
                new String[]{HomeContentPresenter.HERO_IMAGE_SLOT_FALLBACK_URL, HomeContentPresenter.HERO_IMAGE_SLOT_FALLBACK_ALT});
        map.put(ImageSlotSeeder.ACCUEIL_PRESENTATION_SLUG,
                new String[]{ImageSlotSeeder.ACCUEIL_PRESENTATION_FALLBACK_URL, ImageSlotSeeder.ACCUEIL_PRESENTATION_FALLBACK_ALT});
        map.put(ImageSlotSeeder.PRESTATION_EVENEMENTIEL_SLUG,
                new String[]{ImageSlotSeeder.PRESTATION_EVENEMENTIEL_FALLBACK_URL, ImageSlotSeeder.PRESTATION_EVENEMENTIEL_FALLBACK_ALT});
        map.put(ImageSlotSeeder.PRESTATION_CYNOPHILE_SLUG,
                new String[]{ImageSlotSeeder.PRESTATION_CYNOPHILE_FALLBACK_URL, ImageSlotSeeder.PRESTATION_CYNOPHILE_FALLBACK_ALT});
        map.put(ImageSlotSeeder.PRESTATION_FILTRAGE_SLUG,
                new String[]{ImageSlotSeeder.PRESTATION_FILTRAGE_FALLBACK_URL, ImageSlotSeeder.PRESTATION_FILTRAGE_FALLBACK_ALT});
        map.put(ImageSlotSeeder.PRESTATION_VIP_SLUG,
                new String[]{ImageSlotSeeder.PRESTATION_VIP_FALLBACK_URL, ImageSlotSeeder.PRESTATION_VIP_FALLBACK_ALT});
        map.put(ImageSlotSeeder.GALERIE_OP_1_SLUG,
                new String[]{ImageSlotSeeder.GALERIE_OP_1_FALLBACK_URL, ImageSlotSeeder.GALERIE_OP_1_FALLBACK_ALT});
        map.put(ImageSlotSeeder.GALERIE_OP_2_SLUG,
                new String[]{ImageSlotSeeder.GALERIE_OP_2_FALLBACK_URL, ImageSlotSeeder.GALERIE_OP_2_FALLBACK_ALT});
        map.put(ImageSlotSeeder.GALERIE_OP_3_SLUG,
                new String[]{ImageSlotSeeder.GALERIE_OP_3_FALLBACK_URL, ImageSlotSeeder.GALERIE_OP_3_FALLBACK_ALT});
        map.put(ImageSlotSeeder.GALERIE_OP_4_SLUG,
                new String[]{ImageSlotSeeder.GALERIE_OP_4_FALLBACK_URL, ImageSlotSeeder.GALERIE_OP_4_FALLBACK_ALT});
        map.put(ImageSlotSeeder.APROPOS_COMMANDEMENT_SLUG,
                new String[]{ImageSlotSeeder.APROPOS_COMMANDEMENT_FALLBACK_URL, ImageSlotSeeder.APROPOS_COMMANDEMENT_FALLBACK_ALT});
        map.put(ImageSlotSeeder.APROPOS_UNITE_1_SLUG,
                new String[]{ImageSlotSeeder.APROPOS_UNITE_1_FALLBACK_URL, ImageSlotSeeder.APROPOS_UNITE_1_FALLBACK_ALT});
        map.put(ImageSlotSeeder.APROPOS_UNITE_2_SLUG,
                new String[]{ImageSlotSeeder.APROPOS_UNITE_2_FALLBACK_URL, ImageSlotSeeder.APROPOS_UNITE_2_FALLBACK_ALT});
        map.put(ImageSlotSeeder.APROPOS_MOSAIQUE_1_SLUG,
                new String[]{ImageSlotSeeder.APROPOS_MOSAIQUE_1_FALLBACK_URL, ImageSlotSeeder.APROPOS_MOSAIQUE_1_FALLBACK_ALT});
        map.put(ImageSlotSeeder.APROPOS_MOSAIQUE_2_SLUG,
                new String[]{ImageSlotSeeder.APROPOS_MOSAIQUE_2_FALLBACK_URL, ImageSlotSeeder.APROPOS_MOSAIQUE_2_FALLBACK_ALT});
        map.put(ImageSlotSeeder.APROPOS_MOSAIQUE_3_SLUG,
                new String[]{ImageSlotSeeder.APROPOS_MOSAIQUE_3_FALLBACK_URL, ImageSlotSeeder.APROPOS_MOSAIQUE_3_FALLBACK_ALT});
        map.put(ImageSlotSeeder.APROPOS_MOSAIQUE_4_SLUG,
                new String[]{ImageSlotSeeder.APROPOS_MOSAIQUE_4_FALLBACK_URL, ImageSlotSeeder.APROPOS_MOSAIQUE_4_FALLBACK_ALT});
        map.put(ImageSlotSeeder.APROPOS_MOSAIQUE_5_SLUG,
                new String[]{ImageSlotSeeder.APROPOS_MOSAIQUE_5_FALLBACK_URL, ImageSlotSeeder.APROPOS_MOSAIQUE_5_FALLBACK_ALT});
        map.put(ImageSlotSeeder.APROPOS_MOSAIQUE_6_SLUG,
                new String[]{ImageSlotSeeder.APROPOS_MOSAIQUE_6_FALLBACK_URL, ImageSlotSeeder.APROPOS_MOSAIQUE_6_FALLBACK_ALT});
        map.put(ImageSlotSeeder.PAGE_PRESTA_EVENEMENTIEL_SLUG,
                new String[]{ImageSlotSeeder.PAGE_PRESTA_EVENEMENTIEL_FALLBACK_URL, ImageSlotSeeder.PAGE_PRESTA_EVENEMENTIEL_FALLBACK_ALT});
        map.put(ImageSlotSeeder.PAGE_PRESTA_CYNOPHILE_SLUG,
                new String[]{ImageSlotSeeder.PAGE_PRESTA_CYNOPHILE_FALLBACK_URL, ImageSlotSeeder.PAGE_PRESTA_CYNOPHILE_FALLBACK_ALT});
        map.put(ImageSlotSeeder.PAGE_PRESTA_FILTRAGE_SLUG,
                new String[]{ImageSlotSeeder.PAGE_PRESTA_FILTRAGE_FALLBACK_URL, ImageSlotSeeder.PAGE_PRESTA_FILTRAGE_FALLBACK_ALT});
        map.put(ImageSlotSeeder.PAGE_PRESTA_VIP_SLUG,
                new String[]{ImageSlotSeeder.PAGE_PRESTA_VIP_FALLBACK_URL, ImageSlotSeeder.PAGE_PRESTA_VIP_FALLBACK_ALT});
        map.put(ImageSlotSeeder.CONTACT_AGENTS_SLUG,
                new String[]{ImageSlotSeeder.CONTACT_AGENTS_FALLBACK_URL, ImageSlotSeeder.CONTACT_AGENTS_FALLBACK_ALT});
        return Map.copyOf(map);
    }

    /** Texte d'origine sous chaque vignette de la Galerie Opérationnelle. */
    private static final Map<String, String> TEXT_FALLBACKS = Map.of(
            ImageSlotSeeder.ACCUEIL_PRESENTATION_SLUG, ImageSlotSeeder.ACCUEIL_PRESENTATION_FALLBACK_TEXT,
            ImageSlotSeeder.GALERIE_OP_1_SLUG, ImageSlotSeeder.GALERIE_OP_1_FALLBACK_TEXT,
            ImageSlotSeeder.GALERIE_OP_2_SLUG, ImageSlotSeeder.GALERIE_OP_2_FALLBACK_TEXT,
            ImageSlotSeeder.GALERIE_OP_3_SLUG, ImageSlotSeeder.GALERIE_OP_3_FALLBACK_TEXT,
            ImageSlotSeeder.GALERIE_OP_4_SLUG, ImageSlotSeeder.GALERIE_OP_4_FALLBACK_TEXT);

    /** Titre d'origine de chaque vignette de la Galerie Opérationnelle. */
    private static final Map<String, String> TITLE_FALLBACKS = Map.of(
            ImageSlotSeeder.ACCUEIL_PRESENTATION_SLUG, ImageSlotSeeder.ACCUEIL_PRESENTATION_FALLBACK_TITLE,
            ImageSlotSeeder.GALERIE_OP_1_SLUG, ImageSlotSeeder.GALERIE_OP_1_FALLBACK_TITLE,
            ImageSlotSeeder.GALERIE_OP_2_SLUG, ImageSlotSeeder.GALERIE_OP_2_FALLBACK_TITLE,
            ImageSlotSeeder.GALERIE_OP_3_SLUG, ImageSlotSeeder.GALERIE_OP_3_FALLBACK_TITLE,
            ImageSlotSeeder.GALERIE_OP_4_SLUG, ImageSlotSeeder.GALERIE_OP_4_FALLBACK_TITLE);

    private final ImageSlotRepository slotRepository;
    private final MediaAssetRepository mediaRepository;
    private final PageContentService pageContentService;
    private final HeroMediaService heroMediaService;

    public MediaSectionsAdminController(ImageSlotRepository slotRepository,
                                         MediaAssetRepository mediaRepository,
                                         PageContentService pageContentService,
                                         HeroMediaService heroMediaService) {
        this.slotRepository = slotRepository;
        this.mediaRepository = mediaRepository;
        this.pageContentService = pageContentService;
        this.heroMediaService = heroMediaService;
    }

    /**
     * Écran dédié : au lieu d'une liste de cartes, une maquette de la bannière
     * d'accueil à l'échelle, avec la photo du diaporama à sa vraie place. Le
     * titre et le sous-titre affichés sont ceux réellement publiés.
     */
    @GetMapping("/hero")
    public String hero(Model model) {
        var publishedHero = pageContentService.getPublished(PageContentService.ACCUEIL_SLUG).hero();
        // Photothèque, bornes du zoom… (les cartes génériques ne sont pas utilisées ici).
        render(Section.HERO, model, List.of());
        model.addAttribute("hero", publishedHero);
        // La photo 1 du diaporama suit l'emplacement publié depuis l'éditeur de pages.
        model.addAttribute("heroSlides", heroMediaService.slides(publishedHero.heroImageSlot()));
        model.addAttribute("heroAnimations", heroMediaService.animations());
        model.addAttribute("heroCard", heroMediaService.card());
        return "admin/medias-hero";
    }

    /** Catégorie, titre et contexte d'une photo du diaporama du hero. */
    @PostMapping("/hero/diaporama/{position}/textes")
    public String heroSlideTexts(@PathVariable int position,
                                 @RequestParam(required = false) String kicker,
                                 @RequestParam(required = false) String title,
                                 @RequestParam(required = false) String tag,
                                 RedirectAttributes redirectAttributes) {
        List<String> errors = heroMediaService.updateSlideTexts(position, kicker, title, tag);
        if (errors.isEmpty()) {
            redirectAttributes.addFlashAttribute("success", "Textes de la photo " + position + " du diaporama enregistrés.");
        } else {
            redirectAttributes.addFlashAttribute("error", String.join(" ", errors));
        }
        return "redirect:/admin/medias/hero#photo-" + position;
    }

    /** Titre et texte de la carte affichée sous le logo, à côté du diaporama. */
    @PostMapping("/hero/carte")
    public String heroCard(@RequestParam(required = false) String title,
                           @RequestParam(required = false) String text,
                           RedirectAttributes redirectAttributes) {
        List<String> errors = heroMediaService.updateCard(title, text);
        if (errors.isEmpty()) {
            redirectAttributes.addFlashAttribute("success", "Carte sous le logo enregistrée.");
        } else {
            redirectAttributes.addFlashAttribute("error", String.join(" ", errors));
        }
        return "redirect:/admin/medias/hero#carte-logo";
    }

    @GetMapping("/engagement")
    public String engagement(Model model) {
        return render(Section.ENGAGEMENT, model);
    }

    @GetMapping("/galerie-operationnelle")
    public String galerieOperationnelle(Model model) {
        return render(Section.GALERIE_OP, model);
    }

    @GetMapping("/expertises")
    public String expertises(Model model) {
        return render(Section.EXPERTISES, model);
    }

    @GetMapping("/apropos-organigramme")
    public String aproposOrganigramme(Model model) {
        return render(Section.APROPOS_ORGANIGRAMME, model);
    }

    @GetMapping("/apropos-mosaique")
    public String aproposMosaique(Model model) {
        return render(Section.APROPOS_MOSAIQUE, model);
    }

    @GetMapping("/prestations-evenementiel")
    public String prestationsEvenementiel(Model model) {
        return render(Section.PRESTA_EVENEMENTIEL, model);
    }

    @GetMapping("/prestations-gardiennage")
    public String prestationsGardiennage(Model model) {
        return render(Section.PRESTA_GARDIENNAGE, model);
    }

    @GetMapping("/prestations-maitre-chien")
    public String prestationsMaitreChien(Model model) {
        return render(Section.PRESTA_CYNOPHILE, model);
    }

    @GetMapping("/contact-agents")
    public String contactAgents(Model model) {
        return render(Section.CONTACT_AGENTS, model);
    }

    /**
     * Affecte à un emplacement une photo déjà présente dans la médiathèque,
     * sans nouveau téléversement.
     */
    @PostMapping("/slot/{slotId}/assigner")
    public String assignExisting(@PathVariable Long slotId,
                                  @RequestParam Long mediaId,
                                  @RequestParam String section,
                                  RedirectAttributes redirectAttributes) {
        String target = redirectFor(section);

        ImageSlot slot = slotRepository.findById(slotId).orElse(null);
        MediaAsset asset = mediaRepository.findById(mediaId).orElse(null);
        if (slot == null || asset == null) {
            redirectAttributes.addFlashAttribute("error", "Emplacement ou image introuvable.");
            return target;
        }
        if (asset.isVideo()) {
            redirectAttributes.addFlashAttribute("error", "Une vidéo ne peut pas remplacer une image de page.");
            return target;
        }

        slot.setCurrentMedia(asset);
        // Le cadrage de la photothèque sert de point de départ ; il reste
        // ajustable pour cet emplacement, qui n'a pas forcément le même format.
        MediaCrop.copy(asset, slot);
        slot.setUpdatedAt(Instant.now());
        slotRepository.save(slot);
        redirectAttributes.addFlashAttribute("success", "Image mise à jour pour « " + slot.getLabel() + " ».");
        return target;
    }

    /**
     * Enregistre l'article : le cadrage de l'emplacement (photo d'origine
     * comprise) et, s'il est envoyé, le texte affiché sous la photo.
     */
    @PostMapping("/slot/{slotId}/cadrage")
    public String updateSlotCrop(@PathVariable Long slotId,
                                  @RequestParam String section,
                                  @RequestParam(required = false) Double cropFocusX,
                                  @RequestParam(required = false) Double cropFocusY,
                                  @RequestParam(required = false) Double cropZoom,
                                  @RequestParam(required = false) String title,
                                  @RequestParam(required = false) String description,
                                  RedirectAttributes redirectAttributes) {
        String target = redirectFor(section);

        ImageSlot slot = slotRepository.findById(slotId).orElse(null);
        if (slot == null) {
            redirectAttributes.addFlashAttribute("error", "Emplacement introuvable.");
            return target;
        }

        // Le texte est vérifié avant toute écriture : rien n'est enregistré à moitié.
        String text = description == null ? null : description.strip();
        if (text != null && text.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Le texte de l'article ne peut pas être vide.");
            return target;
        }
        if (text != null && text.length() > ImageSlot.MAX_DESCRIPTION_LENGTH) {
            redirectAttributes.addFlashAttribute("error",
                    "Le texte de l'article ne doit pas dépasser " + ImageSlot.MAX_DESCRIPTION_LENGTH + " caractères.");
            return target;
        }
        String heading = title == null ? null : title.strip();
        if (heading != null && heading.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Le titre de l'article ne peut pas être vide.");
            return target;
        }
        if (heading != null && heading.length() > ImageSlot.MAX_TITLE_LENGTH) {
            redirectAttributes.addFlashAttribute("error",
                    "Le titre de l'article ne doit pas dépasser " + ImageSlot.MAX_TITLE_LENGTH + " caractères.");
            return target;
        }

        MediaCrop.apply(slot, cropFocusX, cropFocusY, cropZoom);
        saveText(slot, heading, text);
        slot.setUpdatedAt(Instant.now());
        slotRepository.save(slot);
        redirectAttributes.addFlashAttribute("success", "Article mis à jour pour « " + slot.getLabel() + " ».");
        return target;
    }

    /** Enregistre le titre et/ou le texte ({@code null} = inchangé). */
    private void saveText(ImageSlot slot, String heading, String text) {
        Section section = Section.ofSlug(slot.getSlug());
        TextSource source = section == null ? TextSource.NONE : section.textSource;
        switch (source) {
            // Revenir mot pour mot au texte d'origine, c'est retrouver l'état « d'origine ».
            case SLOT -> {
                if (text != null) {
                    slot.setDescription(text.equals(TEXT_FALLBACKS.get(slot.getSlug())) ? null : text);
                }
                if (heading != null) {
                    slot.setTitle(heading.equals(TITLE_FALLBACKS.get(slot.getSlug())) ? null : heading);
                }
            }
            case SERVICE -> {
                String newTitle = heading == null || pageContentService.serviceTitle(slot.getSlug()).map(heading::equals).orElse(true)
                        ? null : heading;
                String newText = text == null || pageContentService.serviceDescription(slot.getSlug()).map(text::equals).orElse(true)
                        ? null : text;
                if (newTitle != null || newText != null) {
                    pageContentService.updateServiceText(slot.getSlug(), newTitle, newText);
                }
            }
            case NONE -> {
                // Pas de texte modifiable pour cet emplacement : on l'ignore.
            }
        }
    }

    /** Texte actuellement affiché sous la photo, ou null si l'emplacement n'en a pas. */
    private String currentText(Section section, ImageSlot slot) {
        return switch (section.textSource) {
            case SLOT -> slot.getDescription() != null && !slot.getDescription().isBlank()
                    ? slot.getDescription()
                    : TEXT_FALLBACKS.get(slot.getSlug());
            case SERVICE -> pageContentService.serviceDescription(slot.getSlug()).orElse(null);
            case NONE -> null;
        };
    }

    /** Titre actuellement affiché sous la photo, ou null si l'emplacement n'en a pas. */
    private String currentTitle(Section section, ImageSlot slot) {
        return switch (section.textSource) {
            case SLOT -> slot.getTitle() != null && !slot.getTitle().isBlank()
                    ? slot.getTitle()
                    : TITLE_FALLBACKS.get(slot.getSlug());
            case SERVICE -> pageContentService.serviceTitle(slot.getSlug()).orElse(null);
            case NONE -> null;
        };
    }

    /** Remet l'emplacement sur la photo d'origine du site (currentMedia = null). */
    @PostMapping("/slot/{slotId}/reinitialiser")
    public String resetToDefault(@PathVariable Long slotId,
                                  @RequestParam String section,
                                  RedirectAttributes redirectAttributes) {
        String target = redirectFor(section);

        ImageSlot slot = slotRepository.findById(slotId).orElse(null);
        if (slot == null) {
            redirectAttributes.addFlashAttribute("error", "Emplacement introuvable.");
            return target;
        }

        slot.setCurrentMedia(null);
        // Rétablir, c'est aussi revenir au cadrage d'origine de l'emplacement.
        MediaCrop.apply(slot, null, null, null);
        slot.setUpdatedAt(Instant.now());
        slotRepository.save(slot);
        redirectAttributes.addFlashAttribute("success", "Photo d'origine rétablie pour « " + slot.getLabel() + " ».");
        return target;
    }

    private String render(Section section, Model model) {
        return render(section, model, section.slugs);
    }

    private String render(Section section, Model model, List<String> slugs) {
        List<SlotView> slots = new ArrayList<>();
        for (String slug : slugs) {
            ImageSlot slot = slotRepository.findBySlug(slug).orElse(null);
            if (slot == null) {
                // L'emplacement est créé au démarrage par ImageSlotSeeder ; s'il manque
                // (base figée avant la mise à jour), on n'affiche simplement pas la carte.
                continue;
            }
            String[] fallback = FALLBACKS.getOrDefault(slug, new String[]{null, ""});
            MediaAsset current = slot.getCurrentMedia();
            slots.add(new SlotView(
                    slot.getId(),
                    slot.getSlug(),
                    slot.getLabel(),
                    current != null ? ImageSlotService.publicUrl(current) : fallback[0],
                    current != null ? current.getAltText() : fallback[1],
                    current == null,
                    slot.getUpdatedAt(),
                    current != null ? current.getId() : null,
                    slot.getCropStyle(),
                    current != null ? current.getOriginalFileName() : fileNameOf(fallback[0]),
                    current != null ? current.getSizeKb() : null,
                    slot.getCropFocusX(),
                    slot.getCropFocusY(),
                    slot.getCropZoom(),
                    currentTitle(section, slot),
                    currentText(section, slot)));
        }

        List<LibraryOption> library = mediaRepository.findAll().stream()
                // Les vidéos vivent dans la galerie : un emplacement de page attend une image.
                .filter(a -> !a.isVideo())
                .sorted(Comparator.comparing(MediaAsset::getCreatedAt).reversed())
                .map(a -> new LibraryOption(a.getId(), a.getOriginalFileName(), ImageSlotService.publicUrl(a)))
                .toList();

        model.addAttribute("sectionTitle", section.title);
        model.addAttribute("sectionSubtitle", section.subtitle);
        model.addAttribute("sectionIntro", section.intro);
        model.addAttribute("sectionPath", section.path);
        model.addAttribute("cropRatio", section.cropRatio);
        model.addAttribute("activeKey", section.activeKey);
        model.addAttribute("slots", slots);
        model.addAttribute("libraryOptions", library);
        model.addAttribute("minZoom", MediaCrop.MIN_ZOOM);
        model.addAttribute("maxZoom", MediaCrop.MAX_ZOOM);
        return "admin/medias-section";
    }

    /** Nom de fichier d'une photo d'origine, pour l'afficher comme celles de la médiathèque. */
    private static String fileNameOf(String url) {
        if (url == null) {
            return "";
        }
        int slash = url.lastIndexOf('/');
        return slash < 0 ? url : url.substring(slash + 1);
    }

    /** N'autorise que les trois chemins connus : pas de redirection ouverte. */
    static String redirectFor(String sectionPath) {
        Section section = Section.fromPath(sectionPath);
        return section == null ? "redirect:/admin/medias" : "redirect:/admin/medias/" + section.path;
    }
}
