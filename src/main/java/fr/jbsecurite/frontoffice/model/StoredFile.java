package fr.jbsecurite.frontoffice.model;

/** Résultat d'un enregistrement de fichier sur disque par {@link MediaStorageService}. */
public record StoredFile(String fileName, String contentType, long sizeBytes, int width, int height) {
}
