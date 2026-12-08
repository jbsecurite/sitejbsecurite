package fr.jbsecurite.frontoffice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Un emplacement d'image sur le site public (slug stable référencé par les
 * templates), avec l'image actuellement affichée (nullable : avant la
 * première affectation, le template retombe sur l'image réelle d'origine).
 */
@Entity
@Table(name = "image_slot")
public class ImageSlot implements MediaCrop.Croppable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String slug;

    @Column(nullable = false, length = 200)
    private String label;

    // EAGER volontaire : une poignée d'emplacements seulement, et le template
    // (hors transaction, open-in-view=false) a besoin de currentMedia déjà chargé.
    @ManyToOne
    @JoinColumn(name = "current_media_id")
    private MediaAsset currentMedia;

    /**
     * Cadrage propre à l'emplacement : une même photo n'est pas cadrée pareil
     * dans une vignette portrait et dans une vignette paysage. Il s'applique
     * aussi bien à la photo téléversée qu'à la photo d'origine du site, qui
     * reste ainsi ajustable sans avoir à la remplacer.
     */
    @Column(name = "crop_focus_x")
    private Double cropFocusX;

    @Column(name = "crop_focus_y")
    private Double cropFocusY;

    @Column(name = "crop_zoom")
    private Double cropZoom;

    /**
     * Texte affiché sous la photo sur le site, pour les emplacements qui en ont
     * un en propre (Galerie Opérationnelle). Null = texte d'origine du site.
     */
    @Column(name = "description", length = MAX_DESCRIPTION_LENGTH)
    private String description;

    /** Titre affiché sous la photo (Galerie Opérationnelle). Null = titre d'origine du site. */
    @Column(name = "title", length = MAX_TITLE_LENGTH)
    private String title;

    /** Étiquette catégorie au-dessus du titre (diaporama du hero). Null = texte d'origine. */
    @Column(name = "kicker", length = MAX_SHORT_LENGTH)
    private String kicker;

    /** Pastille contexte / événement (diaporama du hero). Null = texte d'origine. */
    @Column(name = "tag", length = MAX_SHORT_LENGTH)
    private String tag;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static final int MAX_DESCRIPTION_LENGTH = 600;
    public static final int MAX_TITLE_LENGTH = 120;
    public static final int MAX_SHORT_LENGTH = 60;

    public String getKicker() {
        return kicker;
    }

    public void setKicker(String kicker) {
        this.kicker = kicker;
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    public Long getId() {
        return id;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public MediaAsset getCurrentMedia() {
        return currentMedia;
    }

    public void setCurrentMedia(MediaAsset currentMedia) {
        this.currentMedia = currentMedia;
    }

    public double getCropFocusX() {
        return cropFocusX != null ? cropFocusX : MediaCrop.DEFAULT_FOCUS;
    }

    public void setCropFocusX(Double cropFocusX) {
        this.cropFocusX = cropFocusX;
    }

    public double getCropFocusY() {
        return cropFocusY != null ? cropFocusY : MediaCrop.DEFAULT_FOCUS;
    }

    public void setCropFocusY(Double cropFocusY) {
        this.cropFocusY = cropFocusY;
    }

    public double getCropZoom() {
        return cropZoom != null ? cropZoom : MediaCrop.DEFAULT_ZOOM;
    }

    public void setCropZoom(Double cropZoom) {
        this.cropZoom = cropZoom;
    }

    /** Variables CSS du cadrage, à poser en style inline sur la balise img. */
    public String getCropStyle() {
        return MediaCrop.style(getCropFocusX(), getCropFocusY(), getCropZoom());
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
