package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.model.Hero;
import fr.jbsecurite.frontoffice.model.HomeContent;
import fr.jbsecurite.frontoffice.model.LegalFooter;
import fr.jbsecurite.frontoffice.model.Testimonial;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Règles de validation appliquées à la PUBLICATION (pas à l'enregistrement du
 * brouillon, qui doit rester possible à tout moment pendant la frappe/l'autosave).
 */
@Component
public class HomeContentValidator {

    private static final Pattern FRENCH_PHONE = Pattern.compile("^0[1-9](\\s?\\d{2}){4}$");

    public List<String> validate(HomeContent content) {
        List<String> errors = new ArrayList<>();

        validateHero(content.hero(), errors);

        if (content.metrics() == null || content.metrics().size() != 4) {
            errors.add("Il faut exactement 4 compteurs.");
        }

        if (content.services() != null && content.services().size() > 12) {
            errors.add("12 pôles de prestations maximum.");
        }

        if (content.testimonials() != null) {
            if (content.testimonials().size() > 20) {
                errors.add("20 témoignages maximum.");
            }
            for (Testimonial testimonial : content.testimonials()) {
                if (testimonial.rating() < 1 || testimonial.rating() > 5) {
                    errors.add("La note d'un témoignage doit être comprise entre 1 et 5 (« "
                            + testimonial.author() + " »).");
                }
            }
        }

        validateLegal(content.legal(), errors);

        return errors;
    }

    private void validateHero(Hero hero, List<String> errors) {
        if (hero == null) {
            errors.add("La section Hero est obligatoire.");
            return;
        }

        String h1 = hero.titleH1() == null ? "" : hero.titleH1().trim();
        if (h1.length() < 10 || h1.length() > 120) {
            errors.add("Le titre H1 doit contenir entre 10 et 120 caractères.");
        }

        if (hero.subtitle() != null && hero.subtitle().length() > 300) {
            errors.add("Le sous-titre ne doit pas dépasser 300 caractères.");
        }

        if (hero.emergencyPhone() == null || !FRENCH_PHONE.matcher(hero.emergencyPhone().trim()).matches()) {
            errors.add("Le numéro d'urgence doit être un numéro de téléphone français valide.");
        }

        validateCtaPair(hero.ctaPrimaryLabel(), hero.ctaPrimaryHref(), "CTA principal", errors);
        validateCtaPair(hero.ctaSecondaryLabel(), hero.ctaSecondaryHref(), "CTA secondaire", errors);
    }

    private void validateCtaPair(String label, String href, String ctaName, List<String> errors) {
        boolean hasLabel = label != null && !label.isBlank();
        boolean hasHref = href != null && !href.isBlank();
        if (hasLabel != hasHref) {
            errors.add("Le " + ctaName + " doit avoir un libellé ET une cible, ou aucun des deux.");
        }
    }

    private void validateLegal(LegalFooter legal, List<String> errors) {
        if (legal == null || legal.cnapsNumber() == null || legal.cnapsNumber().isBlank()) {
            errors.add("Le numéro CNAPS est obligatoire.");
        }
        if (legal == null || legal.legalNotice() == null || legal.legalNotice().isBlank()) {
            errors.add("La mention légale (Art. L612-14 CSI) est obligatoire.");
        }
    }
}
