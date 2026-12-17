package fr.jbsecurite.frontoffice.seeder;

import fr.jbsecurite.frontoffice.controller.admin.PartnerAdminController;
import fr.jbsecurite.frontoffice.model.MediaAsset;
import fr.jbsecurite.frontoffice.model.Partner;
import fr.jbsecurite.frontoffice.repository.MediaAssetRepository;
import fr.jbsecurite.frontoffice.repository.PartnerRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

/**
 * Installe une seule fois les partenaires d'origine (bandeau « Nos Partenaires ») sur une
 * base qui n'en a aucun, par exemple un nouveau serveur. Les logos sont livrés dans
 * src/main/resources/seed/partenaires et copiés dans la médiathèque (app.media.upload-dir).
 *
 * Un fichier témoin dans la médiathèque empêche toute réinstallation : si l'admin
 * supprime ensuite tous les partenaires, ils ne reviennent pas au redémarrage.
 */
@Component
public class PartnerSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PartnerSeeder.class);
    static final String MARKER = ".partenaires-initialises";

    private record SeedPartner(String name, String logoFile, String contentType,
                               double zoom, double offsetX, double offsetY) {
    }

    private static final List<SeedPartner> PARTNERS = List.of(
            new SeedPartner("saloom night club", "f5682af3-3661-4012-b468-28594d72f2f7.jpg", "image/jpeg", 1.0, 0.0, 0.0),
            new SeedPartner("Agence immo", "008c4897-061a-4bef-ae0c-0af55d47c019.png", "image/png", 1.0, -0.5, -10.0),
            new SeedPartner("Delirium café", "a3413202-552d-4e32-8bab-391a9986d924.jpg", "image/jpeg", 1.0, 0.0, 0.0),
            new SeedPartner("le Red", "4b59e2af-467c-4c3e-a2f3-241a371b5552.webp", "image/webp", 1.18, 1.0, 1.0),
            new SeedPartner("Le Moon nightclub", "4a7c663b-2818-4045-abac-7367ff08a161.png", "image/png", 1.1, 0.0, 0.0),
            new SeedPartner("velocita energies", "815a7811-591a-4779-8d91-1f88fa25e6dd.png", "image/png", 1.0, 0.0, 0.0)
    );

    private final PartnerRepository partnerRepository;
    private final MediaAssetRepository mediaAssetRepository;
    private final Path uploadDir;

    public PartnerSeeder(PartnerRepository partnerRepository, MediaAssetRepository mediaAssetRepository,
                         @Value("${app.media.upload-dir}") String uploadDir) {
        this.partnerRepository = partnerRepository;
        this.mediaAssetRepository = mediaAssetRepository;
        this.uploadDir = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        Path marker = uploadDir.resolve(MARKER);
        if (Files.exists(marker)) {
            return;
        }
        Files.createDirectories(uploadDir);
        if (partnerRepository.count() == 0) {
            int position = 0;
            for (SeedPartner seed : PARTNERS) {
                Partner partner = new Partner();
                partner.setName(seed.name());
                partner.setLogo(logoFor(seed));
                partner.setLogoZoom(seed.zoom());
                partner.setLogoOffsetX(seed.offsetX());
                partner.setLogoOffsetY(seed.offsetY());
                partner.setPosition(position++);
                partner.setCreatedAt(Instant.now());
                partnerRepository.save(partner);
            }
            log.info("{} partenaires d'origine installes.", PARTNERS.size());
        }
        Files.writeString(marker, Instant.now().toString());
    }

    private MediaAsset logoFor(SeedPartner seed) throws IOException {
        byte[] bytes;
        try (InputStream in = new ClassPathResource("seed/partenaires/" + seed.logoFile()).getInputStream()) {
            bytes = in.readAllBytes();
        }
        Path target = uploadDir.resolve(seed.logoFile());
        if (!Files.exists(target)) {
            Files.write(target, bytes);
        }

        MediaAsset existing = mediaAssetRepository.findAll().stream()
                .filter(a -> seed.logoFile().equals(a.getStoredFileName()))
                .findFirst().orElse(null);
        if (existing != null) {
            return existing;
        }

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
        MediaAsset asset = new MediaAsset();
        asset.setStoredFileName(seed.logoFile());
        asset.setOriginalFileName(seed.logoFile());
        asset.setAltText("Logo du partenaire " + seed.name());
        asset.setCategory(PartnerAdminController.LOGO_CATEGORY);
        asset.setContentType(seed.contentType());
        asset.setSizeBytes(bytes.length);
        asset.setWidth(image != null ? image.getWidth() : null);
        asset.setHeight(image != null ? image.getHeight() : null);
        asset.setInGallery(false);
        asset.setCreatedAt(Instant.now());
        return mediaAssetRepository.save(asset);
    }
}
