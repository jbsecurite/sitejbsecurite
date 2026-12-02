package fr.jbsecurite.frontoffice.model;

/**
 * Un partenaire prêt à être rendu : l'URL publique de son logo et le style CSS
 * qui applique le cadrage rond choisi dans le back-office.
 */
public record PartnerView(Long id, String name, String websiteUrl, String logoUrl, String altText,
                           double zoom, double offsetX, double offsetY, String logoStyle) {

    public boolean hasWebsite() {
        return websiteUrl != null && !websiteUrl.isBlank();
    }
}
