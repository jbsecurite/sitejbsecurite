package fr.jbsecurite.frontoffice.model;

import java.util.Locale;

/**
 * Cadrage rectangulaire d'une image, choisi dans l'admin au moment du
 * téléversement.
 *
 * <p>Le fichier téléversé n'est jamais retouché : on mémorise seulement le
 * point focal (en pourcentage de l'image) et un zoom, restitués côté site
 * public sous forme de variables CSS. La feuille de style les applique via
 * {@code object-position} et {@code scale()}, ce qui laisse intacts les effets
 * de survol existants (qui multiplient simplement le zoom choisi).</p>
 */
public final class MediaCrop {

    /** Point focal par défaut : le centre de l'image (comportement historique). */
    public static final double DEFAULT_FOCUS = 50.0;
    /** Zoom neutre : l'image remplit exactement le cadre. */
    public static final double DEFAULT_ZOOM = 1.0;
    /** En dessous de 1, l'image est rétrécie (dézoom) et laisse apparaître le fond du cadre. */
    public static final double MIN_ZOOM = 0.5;
    public static final double MAX_ZOOM = 3.0;

    /** Style à utiliser quand aucun cadrage n'a été choisi (images d'origine du site). */
    public static final String DEFAULT_STYLE = style(DEFAULT_FOCUS, DEFAULT_FOCUS, DEFAULT_ZOOM);

    private MediaCrop() {
    }

    /** Ce qui porte un cadrage : une photo de la médiathèque ou un emplacement du site. */
    public interface Croppable {
        double getCropFocusX();

        double getCropFocusY();

        double getCropZoom();

        void setCropFocusX(Double cropFocusX);

        void setCropFocusY(Double cropFocusY);

        void setCropZoom(Double cropZoom);
    }

    /** Pose un cadrage borné ; des valeurs absentes signifient « cadrage par défaut ». */
    public static void apply(Croppable target, Double focusX, Double focusY, Double zoom) {
        target.setCropFocusX(clampFocus(focusX != null ? focusX : DEFAULT_FOCUS));
        target.setCropFocusY(clampFocus(focusY != null ? focusY : DEFAULT_FOCUS));
        target.setCropZoom(clampZoom(zoom != null ? zoom : DEFAULT_ZOOM));
    }

    public static void copy(Croppable from, Croppable to) {
        apply(to, from.getCropFocusX(), from.getCropFocusY(), from.getCropZoom());
    }

    /** Ramène un point focal dans l'intervalle 0–100 %. */
    public static double clampFocus(double value) {
        return clamp(value, 0.0, 100.0);
    }

    /** Ramène un zoom dans l'intervalle autorisé (dézoom possible jusqu'à MIN_ZOOM). */
    public static double clampZoom(double value) {
        return clamp(value, MIN_ZOOM, MAX_ZOOM);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    /** Les trois variables CSS consommées par la règle {@code img.is-framed}. */
    public static String style(double focusX, double focusY, double zoom) {
        return String.format(Locale.ROOT, "--crop-x:%.1f%%;--crop-y:%.1f%%;--crop-zoom:%.2f",
                clampFocus(focusX), clampFocus(focusY), clampZoom(zoom));
    }
}
