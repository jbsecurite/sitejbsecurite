package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.exception.InvalidMediaException;
import fr.jbsecurite.frontoffice.model.DetectedImageType;
import fr.jbsecurite.frontoffice.model.StoredFile;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Écrit/supprime les fichiers de la médiathèque sur disque (app.media.upload-dir,
 * monté en volume Docker). Le type réel du fichier est détecté par signature
 * binaire : l'extension ou le Content-Type envoyés par le navigateur ne sont
 * jamais pris pour argent comptant.
 */
@Service
public class MediaStorageService {

    private static final int HEADER_BYTES = 16;

    private final Path uploadDir;
    private final long maxSizeBytes;
    private final long maxVideoSizeBytes;

    public MediaStorageService(@Value("${app.media.upload-dir}") String uploadDir,
                                @Value("${app.media.max-size-bytes}") long maxSizeBytes,
                                @Value("${app.media.max-video-size-bytes:104857600}") long maxVideoSizeBytes) {
        this.uploadDir = Path.of(uploadDir).toAbsolutePath().normalize();
        this.maxSizeBytes = maxSizeBytes;
        this.maxVideoSizeBytes = maxVideoSizeBytes;
        try {
            Files.createDirectories(this.uploadDir);
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de créer le dossier de la médiathèque : " + this.uploadDir, e);
        }
    }

    /** Image uniquement (emplacements de pages, logos partenaires…). */
    public StoredFile store(MultipartFile file) {
        return store(file, false);
    }

    /**
     * @param allowVideo vrai pour la médiathèque / galerie : accepte aussi MP4, MOV et WEBM,
     *                   avec leur propre limite de taille (app.media.max-video-size-bytes).
     */
    public StoredFile store(MultipartFile file, boolean allowVideo) {
        if (file == null || file.isEmpty()) {
            throw new InvalidMediaException("Aucun fichier sélectionné.");
        }

        byte[] header;
        try {
            header = readHeader(file);
        } catch (IOException e) {
            throw new InvalidMediaException("Impossible de lire le fichier envoyé.");
        }

        DetectedImageType type = DetectedImageType.detect(header);
        if (type == null || (type.isVideo() && !allowVideo)) {
            throw new InvalidMediaException(allowVideo
                    ? "Format non reconnu. Formats acceptés : JPEG, PNG, WEBP, GIF, MP4, MOV, WEBM."
                    : "Format d'image non reconnu. Formats acceptés : JPEG, PNG, WEBP, GIF.");
        }
        long limit = type.isVideo() ? maxVideoSizeBytes : maxSizeBytes;
        if (file.getSize() > limit) {
            throw new InvalidMediaException((type.isVideo() ? "La vidéo" : "Le fichier")
                    + " dépasse la taille maximale autorisée (" + (limit / (1024 * 1024)) + " Mo).");
        }

        String fileName = UUID.randomUUID() + "." + type.extension();
        Path target = uploadDir.resolve(fileName);
        try (var in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible d'enregistrer le fichier sur disque.", e);
        }

        int[] dimensions = type.isVideo() ? new int[]{0, 0} : readDimensions(target);
        return new StoredFile(fileName, type.contentType(), file.getSize(), dimensions[0], dimensions[1]);
    }

    public void delete(String fileName) {
        try {
            Files.deleteIfExists(uploadDir.resolve(fileName));
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de supprimer le fichier : " + fileName, e);
        }
    }

    /** Lit la largeur/hauteur réelles du fichier. Renvoie {0, 0} si le format n'est pas décodable par ImageIO (ex. WebP sans plugin). */
    private int[] readDimensions(Path file) {
        try {
            BufferedImage image = ImageIO.read(file.toFile());
            if (image == null) {
                return new int[]{0, 0};
            }
            return new int[]{image.getWidth(), image.getHeight()};
        } catch (IOException e) {
            return new int[]{0, 0};
        }
    }

    /** Espace encore disponible sur le volume de stockage de la médiathèque. */
    public long usableSpaceBytes() {
        try {
            return Files.getFileStore(uploadDir).getUsableSpace();
        } catch (IOException e) {
            return 0L;
        }
    }

    public long maxVideoSizeBytes() {
        return maxVideoSizeBytes;
    }

    Path uploadDir() {
        return uploadDir;
    }

    private byte[] readHeader(MultipartFile file) throws IOException {
        try (var in = file.getInputStream()) {
            return in.readNBytes(HEADER_BYTES);
        }
    }
}
