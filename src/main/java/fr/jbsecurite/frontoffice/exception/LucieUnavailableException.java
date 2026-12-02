package fr.jbsecurite.frontoffice.exception;

/** Le service d'IA derrière Lucie est injoignable ou a renvoyé une erreur. */
public class LucieUnavailableException extends RuntimeException {

    public LucieUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
