package fr.jbsecurite.frontoffice.model;

public record Hero(
        String titleH1,
        String subtitle,
        String emergencyPhone,
        String ctaPrimaryLabel,
        String ctaPrimaryHref,
        String ctaSecondaryLabel,
        String ctaSecondaryHref,
        String heroImageSlot
) {
}
