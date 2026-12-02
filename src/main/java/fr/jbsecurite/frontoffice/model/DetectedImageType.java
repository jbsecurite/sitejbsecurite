package fr.jbsecurite.frontoffice.model;

import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * Types de fichiers reconnus par signature binaire (magic bytes), indépendamment
 * de l'extension ou du Content-Type déclarés par le navigateur. Les vidéos ne
 * sont acceptées que là où elles ont un sens (galerie de la médiathèque).
 */
public enum DetectedImageType {

    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png"),
    WEBP("image/webp", "webp"),
    GIF("image/gif", "gif"),
    MP4("video/mp4", "mp4"),
    MOV("video/quicktime", "mov"),
    WEBM("video/webm", "webm");

    /**
     * Marques « ftyp » des conteneurs MP4 vidéo. Liste blanche volontaire : les
     * formats d'image HEIC/AVIF utilisent le même conteneur et doivent être refusés.
     */
    private static final Set<String> MP4_BRANDS = Set.of(
            "isom", "iso2", "iso4", "iso5", "iso6", "mp41", "mp42", "avc1", "M4V ", "MSNV", "3gp4", "3gp5", "dash");

    private final String contentType;
    private final String extension;

    DetectedImageType(String contentType, String extension) {
        this.contentType = contentType;
        this.extension = extension;
    }

    public String contentType() {
        return contentType;
    }

    public String extension() {
        return extension;
    }

    public boolean isVideo() {
        return contentType.startsWith("video/");
    }

    public static DetectedImageType detect(byte[] header) {
        if (startsWith(header, 0xFF, 0xD8, 0xFF)) {
            return JPEG;
        }
        if (startsWith(header, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)) {
            return PNG;
        }
        if (header.length >= 12
                && startsWith(header, 0x52, 0x49, 0x46, 0x46)
                && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P') {
            return WEBP;
        }
        if (startsWith(header, 'G', 'I', 'F', '8')) {
            return GIF;
        }
        if (startsWith(header, 0x1A, 0x45, 0xDF, 0xA3)) {
            return WEBM;
        }
        if (header.length >= 12 && header[4] == 'f' && header[5] == 't' && header[6] == 'y' && header[7] == 'p') {
            String brand = new String(header, 8, 4, StandardCharsets.ISO_8859_1);
            if ("qt  ".equals(brand)) {
                return MOV;
            }
            if (MP4_BRANDS.contains(brand)) {
                return MP4;
            }
        }
        return null;
    }

    private static boolean startsWith(byte[] data, int... bytes) {
        if (data.length < bytes.length) {
            return false;
        }
        for (int i = 0; i < bytes.length; i++) {
            if ((data[i] & 0xFF) != (bytes[i] & 0xFF)) {
                return false;
            }
        }
        return true;
    }
}
