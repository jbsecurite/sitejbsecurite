package fr.jbsecurite.frontoffice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Un partenaire affiché dans le bandeau défilant « Nos Partenaires » de la page
 * d'accueil. Le logo est un média de la médiathèque ; le cadrage rond
 * (zoom + recentrage) est purement CSS : le fichier téléversé n'est jamais
 * retouché, le cadrage reste donc réversible à tout moment.
 */
@Entity
@Table(name = "partner")
public class Partner {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    /** Site du partenaire (facultatif) : rend la pastille cliquable sur le site public. */
    @Column(name = "website_url", length = 300)
    private String websiteUrl;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "logo_media_id", nullable = false)
    private MediaAsset logo;

    /** Agrandissement du logo dans la pastille ronde (1 = logo entier visible). */
    @Column(name = "logo_zoom")
    private Double logoZoom;

    /** Recentrage horizontal du logo, en pourcentage de sa largeur (-50 à 50 ; 0 = centré). */
    @Column(name = "logo_offset_x")
    private Double logoOffsetX;

    /** Recentrage vertical du logo, en pourcentage de sa hauteur (-50 à 50 ; 0 = centré). */
    @Column(name = "logo_offset_y")
    private Double logoOffsetY;

    /** Ordre d'apparition dans le bandeau. */
    @Column(nullable = false)
    private int position;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getWebsiteUrl() {
        return websiteUrl;
    }

    public void setWebsiteUrl(String websiteUrl) {
        this.websiteUrl = websiteUrl;
    }

    public MediaAsset getLogo() {
        return logo;
    }

    public void setLogo(MediaAsset logo) {
        this.logo = logo;
    }

    public double getLogoZoom() {
        return logoZoom == null ? 1.0 : logoZoom;
    }

    public void setLogoZoom(Double logoZoom) {
        this.logoZoom = logoZoom;
    }

    public double getLogoOffsetX() {
        return logoOffsetX == null ? 0.0 : logoOffsetX;
    }

    public void setLogoOffsetX(Double logoOffsetX) {
        this.logoOffsetX = logoOffsetX;
    }

    public double getLogoOffsetY() {
        return logoOffsetY == null ? 0.0 : logoOffsetY;
    }

    public void setLogoOffsetY(Double logoOffsetY) {
        this.logoOffsetY = logoOffsetY;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
