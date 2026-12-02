package fr.jbsecurite.frontoffice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Une candidature envoyée depuis le « Formulaire Express Candidat » de la page
 * Notre équipe. {@code readAt} reste null tant que le gérant ne l'a pas
 * ouverte : elle compte alors dans la cloche et dans « Devis &amp; Alertes ».
 */
@Entity
@Table(name = "candidatures")
public class JobApplication {

    /** Choix proposés par le formulaire (toute autre valeur est refusée). */
    public static final List<String> SPECIALITES = List.of(
            "Agent de Prévention et de Sécurité (CQP APS)",
            "Agent Cynophile / Maître-chien",
            "Agent Sécurité Incendie SSIAP 1",
            "Agent Sécurité Incendie SSIAP 2",
            "Agent Événementiel & Nocturne",
            "Rondier Intervenant Mobile");

    public static final List<String> DISPONIBILITES = List.of(
            "Temps Plein (Jour / Nuit / Week-ends)",
            "Vacations Week-end / Événements",
            "Nuits uniquement",
            "Temps Partiel ciblé");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant readAt;

    @Column(nullable = false, length = 120)
    private String nom;

    @Column(nullable = false, length = 40)
    private String telephone;

    /** Adresse du candidat (accusé de réception). Vide pour les candidatures antérieures au champ. */
    @Column(length = 160)
    private String email;

    @Column(nullable = false, length = 40)
    private String cartePro;

    @Column(nullable = false, length = 80)
    private String specialite;

    @Column(nullable = false, length = 80)
    private String disponibilites;

    /** Vrai si l'e-mail d'alerte au gérant est bien parti. */
    private boolean emailSent;

    public boolean isUnread() {
        return readAt == null;
    }

    /** Date de réception affichée dans le back-office (heure de Paris). */
    public String getCreatedAtLabel() {
        return createdAt == null ? "" : DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                .withZone(ZoneId.of("Europe/Paris")).format(createdAt);
    }

    public Long getId() { return id; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getReadAt() { return readAt; }
    public void setReadAt(Instant readAt) { this.readAt = readAt; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getCartePro() { return cartePro; }
    public void setCartePro(String cartePro) { this.cartePro = cartePro; }
    public String getSpecialite() { return specialite; }
    public void setSpecialite(String specialite) { this.specialite = specialite; }
    public String getDisponibilites() { return disponibilites; }
    public void setDisponibilites(String disponibilites) { this.disponibilites = disponibilites; }
    public boolean isEmailSent() { return emailSent; }
    public void setEmailSent(boolean emailSent) { this.emailSent = emailSent; }
}
