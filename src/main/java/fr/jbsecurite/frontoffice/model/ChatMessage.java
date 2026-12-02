package fr.jbsecurite.frontoffice.model;

/**
 * Un message de la conversation avec Lucie.
 *
 * @param role    {@code "user"} (le visiteur) ou {@code "assistant"} (Lucie) —
 *                les deux rôles attendus par l'API de Claude comme par le SDK Vercel AI
 * @param content texte brut du message
 */
public record ChatMessage(String role, String content) {

    public static final String USER = "user";
    public static final String ASSISTANT = "assistant";

    public boolean isUser() {
        return USER.equals(role);
    }
}
