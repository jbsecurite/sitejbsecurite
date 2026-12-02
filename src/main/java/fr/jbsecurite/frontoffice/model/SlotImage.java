package fr.jbsecurite.frontoffice.model;

/**
 * Image effectivement à afficher pour un emplacement : soit le média
 * actuellement assigné, soit l'image de repli (photo réelle d'origine du
 * site) si l'emplacement n'a encore rien reçu via l'admin.
 *
 * <p>{@code cropStyle} porte le cadrage choisi en back-office sous forme de
 * variables CSS ({@link MediaCrop}) ; il vaut le cadrage par défaut pour une
 * image de repli.</p>
 */
public record SlotImage(String url, String altText, boolean isFallback, String cropStyle) {
}
