package fr.jbsecurite.frontoffice.exception;

/**
 * Levée quand un fichier envoyé n'est pas une image valide (type réel non
 * reconnu malgré son extension/Content-Type déclaré) ou dépasse la taille
 * maximale autorisée.
 */
public class InvalidMediaException extends RuntimeException {

    public InvalidMediaException(String message) {
        super(message);
    }
}
