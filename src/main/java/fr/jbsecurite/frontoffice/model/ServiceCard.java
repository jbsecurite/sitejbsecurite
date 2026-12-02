package fr.jbsecurite.frontoffice.model;


/**
 * Un pôle de prestation avec son image résolue (nullable si aucune photo n'est disponible).
 * {@code videoUrl} (nullable) : vidéo jouée en boucle à la place de la photo, qui sert alors d'affiche.
 */
public record ServiceCard(String icon, String title, String description, SlotImage image, String videoUrl) {
}
