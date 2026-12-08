package fr.jbsecurite.frontoffice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Un fichier image de la médiathèque. Le fichier réel vit sur disque
 * (app.media.upload-dir) ; cette table ne garde que les métadonnées.
 */
@Entity
@Table(name = "media_asset")
public class MediaAsset implements MediaCrop.Croppable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "stored_file_name", nullable = false, unique = true, length = 160)
    private String storedFileName;

    @Column(name = "original_file_name", nullable = false, length = 255)
    private String originalFileName;

    @Column(name = "alt_text", nullable = false, length = 300)
    private String altText;

    @Column(length = 80)
    private String category;

    @Column(name = "content_type", nullable = false, length = 50)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    private Integer width;

    private Integer height;

    /** Si vrai, cette image apparaît dans la galerie photo publique de la page d'accueil. */
    @Column(name = "in_gallery")
    private Boolean inGallery;

    /**
     * Si vrai, le fichier vit dans les ressources statiques du site (src/main/resources/static/assets/images,
     * servi sous /assets/images/**) plutôt que dans le dossier d'upload (servi sous /media/**).
     * Ce sont les photos de la galerie d'origine, importées une fois au démarrage par GalleryMediaSeeder :
     * elles ne peuvent pas être supprimées depuis l'admin (le fichier fait partie du dépôt), seulement
     * masquées de la galerie publique.
     */
    @Column(name = "legacy_asset")
    private Boolean legacyAsset;

    /** Taille d'affichage dans la mosaïque de la galerie publique : wide/tall/big/none (null = none). */
    @Column(name = "gallery_size", length = 10)
    private String gallerySize;

    /** Si vrai, mise en avant par l'admin (glisser-déposer dans la section dédiée de la médiathèque). */
    @Column(name = "featured")
    private Boolean featured;

    /** Position parmi les photos mises en avant (ordre d'affichage) ; null si non mise en avant. */
    @Column(name = "featured_order")
    private Integer featuredOrder;

    /**
     * Cadrage rectangulaire choisi à l'ajout : point focal horizontal/vertical
     * (0–100 %) et zoom (1 à 3). Null = cadrage par défaut (image centrée, sans
     * zoom), c'est-à-dire le comportement d'avant cette fonctionnalité.
     */
    @Column(name = "crop_focus_x")
    private Double cropFocusX;

    @Column(name = "crop_focus_y")
    private Double cropFocusY;

    @Column(name = "crop_zoom")
    private Double cropZoom;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Long getId() {
        return id;
    }

    public String getStoredFileName() {
        return storedFileName;
    }

    public void setStoredFileName(String storedFileName) {
        this.storedFileName = storedFileName;
    }

    public String getOriginalFileName() {
        return originalFileName;
    }

    public void setOriginalFileName(String originalFileName) {
        this.originalFileName = originalFileName;
    }

    public String getAltText() {
        return altText;
    }

    public void setAltText(String altText) {
        this.altText = altText;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    /** Vrai pour une vidéo de la galerie (MP4, MOV, WEBM). */
    public boolean isVideo() {
        return contentType != null && contentType.startsWith("video/");
    }

    public long getSizeKb() {
        return Math.round(sizeBytes / 1024.0);
    }

    public Integer getWidth() {
        return width;
    }

    public void setWidth(Integer width) {
        this.width = width;
    }

    public Integer getHeight() {
        return height;
    }

    public void setHeight(Integer height) {
        this.height = height;
    }

    public boolean isInGallery() {
        return Boolean.TRUE.equals(inGallery);
    }

    public void setInGallery(Boolean inGallery) {
        this.inGallery = inGallery;
    }

    public boolean isLegacyAsset() {
        return Boolean.TRUE.equals(legacyAsset);
    }

    public void setLegacyAsset(Boolean legacyAsset) {
        this.legacyAsset = legacyAsset;
    }

    public String getGallerySize() {
        return gallerySize;
    }

    public void setGallerySize(String gallerySize) {
        this.gallerySize = gallerySize;
    }

    public boolean isFeatured() {
        return Boolean.TRUE.equals(featured);
    }

    public void setFeatured(Boolean featured) {
        this.featured = featured;
    }

    public Integer getFeaturedOrder() {
        return featuredOrder;
    }

    public void setFeaturedOrder(Integer featuredOrder) {
        this.featuredOrder = featuredOrder;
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

    /**
     * Classe CSS de taille de tuile pour la mosaïque de la galerie publique (vide si format standard).
     * Une photo mise en avant prend le format de son emplacement (voir FeaturedSlotLayout).
     */
    public String getGallerySizeClass() {
        String size = isFeatured() && FeaturedSlotLayout.isSlot(featuredOrder)
                ? FeaturedSlotLayout.sizeOf(featuredOrder)
                : gallerySize;
        if (size == null) {
            return "";
        }
        return switch (size) {
            case "big" -> "gal__item--big";
            case "wide" -> "gal__item--wide";
            case "tall" -> "gal__item--tall";
            default -> "";
        };
    }
}
