package fr.jbsecurite.frontoffice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Une conversation d'un visiteur avec Lucie (une par visite). Chaque nouvelle
 * question la repasse en « non lue » pour que la cloche du back-office s'allume.
 */
@Entity
@Table(name = "lucie_conversations")
public class LucieConversation {

    private static final DateTimeFormatter LABEL = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.of("Europe/Paris"));

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    /** Null tant que le gérant n'a pas ouvert la conversation depuis la dernière question. */
    private Instant readAt;

    private int questionCount;

    /** Première question du visiteur (aperçu sous la cloche). */
    @Column(nullable = false, length = 500)
    private String firstQuestion;

    /** Échanges complets : « Visiteur : … » / « Lucie : … ». */
    @Lob
    @Column(nullable = false)
    private String transcript = "";

    /** Vrai si l'alerte e-mail au gérant est bien partie. */
    private boolean emailSent;

    public boolean isUnread() {
        return readAt == null;
    }

    public String getUpdatedAtLabel() {
        return updatedAt == null ? "" : LABEL.format(updatedAt);
    }

    public String getCreatedAtLabel() {
        return createdAt == null ? "" : LABEL.format(createdAt);
    }

    public void addExchange(String question, String reply, Instant now) {
        transcript = transcript + "Visiteur : " + question + "\nLucie : " + reply + "\n\n";
        questionCount++;
        updatedAt = now;
        readAt = null;
    }

    public Long getId() { return id; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public Instant getReadAt() { return readAt; }
    public void setReadAt(Instant readAt) { this.readAt = readAt; }
    public int getQuestionCount() { return questionCount; }
    public String getFirstQuestion() { return firstQuestion; }
    public void setFirstQuestion(String firstQuestion) { this.firstQuestion = firstQuestion; }
    public String getTranscript() { return transcript; }
    public boolean isEmailSent() { return emailSent; }
    public void setEmailSent(boolean emailSent) { this.emailSent = emailSent; }
}
