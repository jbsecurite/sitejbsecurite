package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.model.PageTextSchemas;

import fr.jbsecurite.frontoffice.seeder.ImageSlotSeeder;
import fr.jbsecurite.frontoffice.model.MediaCrop;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Prépare les textes d'une page simple pour son template public : la table
 * {@code t} (clé → texte) plus quelques valeurs dérivées (liens tel:/WhatsApp
 * à partir des numéros saisis, compteurs animés de Notre Équipe).
 */
@Component
public class PageTextPresenter {

    private static final Pattern COUNTER = Pattern.compile("^(\\d{1,6})(\\D.*)?$");
    private static final String[] STAT_COLORS = {"c-navy", "c-blue", "c-gold", "c-navy"};

    private final ImageSlotService imageSlotService;

    public PageTextPresenter(ImageSlotService imageSlotService) {
        this.imageSlotService = imageSlotService;
    }

    /**
     * Photos de la page À propos (Notre Équipe), gérées depuis la médiathèque.
     * Tant que le gérant n'a rien changé, ce sont les photos d'origine du site.
     */
    private void addEquipeImages(Model model) {
        model.addAttribute("defaultCropStyle", MediaCrop.DEFAULT_STYLE);
        model.addAttribute("cmdImage", imageSlotService.resolve(ImageSlotSeeder.APROPOS_COMMANDEMENT_SLUG,
                ImageSlotSeeder.APROPOS_COMMANDEMENT_FALLBACK_URL, ImageSlotSeeder.APROPOS_COMMANDEMENT_FALLBACK_ALT));
        model.addAttribute("unitImage1", imageSlotService.resolve(ImageSlotSeeder.APROPOS_UNITE_1_SLUG,
                ImageSlotSeeder.APROPOS_UNITE_1_FALLBACK_URL, ImageSlotSeeder.APROPOS_UNITE_1_FALLBACK_ALT));
        model.addAttribute("unitImage2", imageSlotService.resolve(ImageSlotSeeder.APROPOS_UNITE_2_SLUG,
                ImageSlotSeeder.APROPOS_UNITE_2_FALLBACK_URL, ImageSlotSeeder.APROPOS_UNITE_2_FALLBACK_ALT));
        model.addAttribute("mosaicImage1", imageSlotService.resolve(ImageSlotSeeder.APROPOS_MOSAIQUE_1_SLUG,
                ImageSlotSeeder.APROPOS_MOSAIQUE_1_FALLBACK_URL, ImageSlotSeeder.APROPOS_MOSAIQUE_1_FALLBACK_ALT));
        model.addAttribute("mosaicImage2", imageSlotService.resolve(ImageSlotSeeder.APROPOS_MOSAIQUE_2_SLUG,
                ImageSlotSeeder.APROPOS_MOSAIQUE_2_FALLBACK_URL, ImageSlotSeeder.APROPOS_MOSAIQUE_2_FALLBACK_ALT));
        model.addAttribute("mosaicImage3", imageSlotService.resolve(ImageSlotSeeder.APROPOS_MOSAIQUE_3_SLUG,
                ImageSlotSeeder.APROPOS_MOSAIQUE_3_FALLBACK_URL, ImageSlotSeeder.APROPOS_MOSAIQUE_3_FALLBACK_ALT));
        model.addAttribute("mosaicImage4", imageSlotService.resolve(ImageSlotSeeder.APROPOS_MOSAIQUE_4_SLUG,
                ImageSlotSeeder.APROPOS_MOSAIQUE_4_FALLBACK_URL, ImageSlotSeeder.APROPOS_MOSAIQUE_4_FALLBACK_ALT));
        model.addAttribute("mosaicImage5", imageSlotService.resolve(ImageSlotSeeder.APROPOS_MOSAIQUE_5_SLUG,
                ImageSlotSeeder.APROPOS_MOSAIQUE_5_FALLBACK_URL, ImageSlotSeeder.APROPOS_MOSAIQUE_5_FALLBACK_ALT));
        model.addAttribute("mosaicImage6", imageSlotService.resolve(ImageSlotSeeder.APROPOS_MOSAIQUE_6_SLUG,
                ImageSlotSeeder.APROPOS_MOSAIQUE_6_FALLBACK_URL, ImageSlotSeeder.APROPOS_MOSAIQUE_6_FALLBACK_ALT));
    }

    /** Photos des cartes de la page Nos Prestations, gérées depuis la médiathèque. */
    private void addPrestationsImages(Model model) {
        model.addAttribute("defaultCropStyle", MediaCrop.DEFAULT_STYLE);
        model.addAttribute("prestaEvenementielImage", imageSlotService.resolve(ImageSlotSeeder.PAGE_PRESTA_EVENEMENTIEL_SLUG,
                ImageSlotSeeder.PAGE_PRESTA_EVENEMENTIEL_FALLBACK_URL, ImageSlotSeeder.PAGE_PRESTA_EVENEMENTIEL_FALLBACK_ALT));
        model.addAttribute("prestaCynophileImage", imageSlotService.resolve(ImageSlotSeeder.PAGE_PRESTA_CYNOPHILE_SLUG,
                ImageSlotSeeder.PAGE_PRESTA_CYNOPHILE_FALLBACK_URL, ImageSlotSeeder.PAGE_PRESTA_CYNOPHILE_FALLBACK_ALT));
        model.addAttribute("prestaFiltrageImage", imageSlotService.resolve(ImageSlotSeeder.PAGE_PRESTA_FILTRAGE_SLUG,
                ImageSlotSeeder.PAGE_PRESTA_FILTRAGE_FALLBACK_URL, ImageSlotSeeder.PAGE_PRESTA_FILTRAGE_FALLBACK_ALT));
        model.addAttribute("prestaVipImage", imageSlotService.resolve(ImageSlotSeeder.PAGE_PRESTA_VIP_SLUG,
                ImageSlotSeeder.PAGE_PRESTA_VIP_FALLBACK_URL, ImageSlotSeeder.PAGE_PRESTA_VIP_FALLBACK_ALT));
    }

    public void populateModel(Model model, String slug, Map<String, String> texts) {
        model.addAttribute("t", texts);
        switch (slug) {
            case PageTextSchemas.PRESTATIONS_SLUG -> {
                model.addAttribute("quickPhoneHref", telHref(texts.get("quickPhone")));
                model.addAttribute("urgentPhoneHref", telHref(texts.get("urgentPhone")));
                addPrestationsImages(model);
            }
            case PageTextSchemas.EQUIPE_SLUG -> {
                model.addAttribute("hrStats", stats(texts));
                addEquipeImages(model);
            }
            case PageTextSchemas.CONTACT_SLUG -> {
                model.addAttribute("urgentPhoneHref", telHref(texts.get("urgentPhone")));
                model.addAttribute("standardPhoneHref", telHref(texts.get("standardPhone")));
                model.addAttribute("whatsappHref", whatsappHref(texts.get("whatsappPhone")));
                model.addAttribute("emailHref", "mailto:" + texts.get("email").trim());
                model.addAttribute("defaultCropStyle", MediaCrop.DEFAULT_STYLE);
                model.addAttribute("contactAgentsImage", imageSlotService.resolve(ImageSlotSeeder.CONTACT_AGENTS_SLUG,
                        ImageSlotSeeder.CONTACT_AGENTS_FALLBACK_URL, ImageSlotSeeder.CONTACT_AGENTS_FALLBACK_ALT));
            }
            default -> {
            }
        }
    }

    /** « 07 62 10 74 18 » → « tel:+33762107418 » ; tout autre format garde ses chiffres. */
    static String telHref(String phone) {
        String digits = phone == null ? "" : phone.replaceAll("[^0-9+]", "");
        if (digits.matches("0\\d{9}")) {
            digits = "+33" + digits.substring(1);
        }
        return "tel:" + digits;
    }

    static String whatsappHref(String phone) {
        String digits = phone == null ? "" : phone.replaceAll("\\D", "");
        if (digits.matches("0\\d{9}")) {
            digits = "33" + digits.substring(1);
        }
        return "https://wa.me/" + digits;
    }

    /** Un indicateur « 100% » ou « 24/7 » garde son animation de compteur ; « SST » s'affiche tel quel. */
    private static List<HrStat> stats(Map<String, String> texts) {
        List<HrStat> stats = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            String value = texts.get("stat" + i + "Value");
            Matcher matcher = COUNTER.matcher(value.trim());
            boolean animated = matcher.matches() && !"0".equals(matcher.group(1));
            stats.add(new HrStat(value, texts.get("stat" + i + "Label"), STAT_COLORS[i - 1],
                    animated ? matcher.group(1) : null,
                    animated && matcher.group(2) != null ? matcher.group(2) : ""));
        }
        return stats;
    }

    public record HrStat(String value, String label, String color, String count, String suffix) {
    }
}
