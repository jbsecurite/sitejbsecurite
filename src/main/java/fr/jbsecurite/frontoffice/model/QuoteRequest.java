package fr.jbsecurite.frontoffice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Une demande de devis envoyée depuis le formulaire de la page Devis &amp; Contact.
 * {@code readAt} reste null tant que le gérant ne l'a pas ouverte : c'est ce
 * qui alimente le compteur de la cloche du back-office.
 */
@Entity
@Table(name = "devis")
public class QuoteRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant readAt;

    @Column(nullable = false, length = 80)
    private String mission;

    @Column(nullable = false, length = 80)
    private String urgence;

    @Column(length = 80)
    private String zone;

    @Column(length = 80)
    private String effectif;

    @Column(length = 20)
    private String dateDebut;

    @Column(length = 20)
    private String dateFin;

    @Column(length = 5)
    private String heureDebut;

    @Column(length = 5)
    private String heureFin;

    @Column(length = 120)
    private String horaires;

    @Column(nullable = false, length = 120)
    private String nom;

    @Column(length = 120)
    private String societe;

    @Column(nullable = false, length = 40)
    private String telephone;

    @Column(nullable = false, length = 160)
    private String email;

    @Column(length = 3000)
    private String details;

    /** Vrai si l'e-mail de notification au gérant est bien parti. */
    private boolean emailSent;

    public boolean isUrgent() {
        return QuoteOptions.URGENCE_24H_LABEL.equals(urgence);
    }

    public boolean isUnread() {
        return readAt == null;
    }

    /** Date de réception affichée dans le back-office (heure de Paris). */
    public String getCreatedAtLabel() {
        return createdAt == null ? "" : java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                .withZone(java.time.ZoneId.of("Europe/Paris")).format(createdAt);
    }

    public Long getId() { return id; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getReadAt() { return readAt; }
    public void setReadAt(Instant readAt) { this.readAt = readAt; }
    public String getMission() { return mission; }
    public void setMission(String mission) { this.mission = mission; }
    public String getUrgence() { return urgence; }
    public void setUrgence(String urgence) { this.urgence = urgence; }
    public String getZone() { return zone; }
    public void setZone(String zone) { this.zone = zone; }
    public String getEffectif() { return effectif; }
    public void setEffectif(String effectif) { this.effectif = effectif; }
    public String getDateDebut() { return dateDebut; }
    public void setDateDebut(String dateDebut) { this.dateDebut = dateDebut; }
    public String getDateFin() { return dateFin; }
    public void setDateFin(String dateFin) { this.dateFin = dateFin; }
    public String getHeureDebut() { return heureDebut; }
    public void setHeureDebut(String heureDebut) { this.heureDebut = heureDebut; }
    public String getHeureFin() { return heureFin; }
    public void setHeureFin(String heureFin) { this.heureFin = heureFin; }
    public String getHoraires() { return horaires; }
    public void setHoraires(String horaires) { this.horaires = horaires; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getSociete() { return societe; }
    public void setSociete(String societe) { this.societe = societe; }
    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
    public boolean isEmailSent() { return emailSent; }
    public void setEmailSent(boolean emailSent) { this.emailSent = emailSent; }
}
