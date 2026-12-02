package fr.jbsecurite.frontoffice.seeder;

import fr.jbsecurite.frontoffice.model.MediaAsset;
import fr.jbsecurite.frontoffice.repository.MediaAssetRepository;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Importe une seule fois (au tout premier démarrage) les photos de la galerie publique
 * d'origine — jusque-là codées en dur dans index.html — comme {@link MediaAsset} avec
 * legacyAsset=true et inGallery=true, afin qu'elles soient gérables (masquer/éditer les
 * balises) depuis la médiathèque admin. Le fichier réel reste dans
 * src/main/resources/static/assets/images (servi sous /assets/images/**) : ce seeder ne
 * copie rien, il ne fait qu'enregistrer les métadonnées.
 *
 * L'ordre d'insertion (createdAt croissant, une seconde d'écart entre chaque) reproduit
 * l'ordre de la mosaïque d'origine ; les photos ajoutées ensuite depuis l'admin ont un
 * createdAt réel forcément postérieur et s'ajoutent donc à la suite.
 */
@Component
public class GalleryMediaSeeder implements ApplicationRunner {

    private record GalleryPhoto(String fileName, String caption, String category, String size) {
    }

    private static final List<GalleryPhoto> PHOTOS = List.of(
            new GalleryPhoto("equipe-scene-festival.webp", "Dispositif complet devant la scène d'un festival", "Événementiel", "big"),
            new GalleryPhoto("agent-dos-securite-privee.webp", "Présence visible et identifiable", "Nos équipes", "tall"),
            new GalleryPhoto("palpation-discotheque.webp", "Contrôle d'accès en discothèque", "Nuit & filtrage", "none"),
            new GalleryPhoto("equipe-entree-etablissement.webp", "Équipe en poste à l'entrée d'un établissement", "Nuit & filtrage", "tall"),
            new GalleryPhoto("vip-van-artiste.webp", "Mission événementielle", "Événementiel", "none"),
            new GalleryPhoto("equipe-evenement-barnum.webp", "Sécurisation d'un événement en plein air", "Événementiel", "wide"),
            new GalleryPhoto("maitre-chien.webp", "Agent cynophile et son chien", "Cynophile", "tall"),
            new GalleryPhoto("agents-nuit-rue.webp", "Surveillance de nuit en centre-ville", "Nuit & filtrage", "none"),
            new GalleryPhoto("equipe-banniere.webp", "Effectifs JB Sécurité déployés", "Nos équipes", "wide"),
            new GalleryPhoto("controle-file-attente.webp", "Gestion de file d'attente", "Nuit & filtrage", "none"),
            new GalleryPhoto("agent-client-evenement-prive.webp", "Relation client lors d'une soirée privée", "Accueil & accréditations", "none"),
            new GalleryPhoto("equipe-festival-exterieur.webp", "Coordination sur un rassemblement extérieur", "Événementiel", "tall"),
            new GalleryPhoto("palpation-soiree.webp", "Palpation de sécurité en soirée", "Nuit & filtrage", "none"),
            new GalleryPhoto("agent-portrait.webp", "Agent en poste, oreillette radio", "Nos équipes", "tall"),
            new GalleryPhoto("cynophile-duo-porsche.webp", "Binôme maître-chien lors d'un événement privé", "Cynophile", "none"),
            new GalleryPhoto("controle-acces-grille.webp", "Filtrage à une entrée sécurisée", "Nuit & filtrage", "none"),
            new GalleryPhoto("vip-van-accompagnement.webp", "Équipe JB Sécurité en mission événementielle", "Événementiel", "big"),
            new GalleryPhoto("equipe-discotheque.webp", "Équipe soudée en établissement de nuit", "Nos équipes", "none"),
            new GalleryPhoto("agent-inauguration.webp", "Inauguration et accueil du public", "Événementiel", "none"),
            new GalleryPhoto("filtrage-grille-nuit.webp", "Filtrage nocturne", "Nuit & filtrage", "none"),
            new GalleryPhoto("agent-soiree.webp", "Présence rassurante en soirée", "Nuit & filtrage", "none"),
            new GalleryPhoto("mission-7.webp", "Agent en poste un soir de neige", "Nuit & filtrage", "tall"),
            new GalleryPhoto("mission-8.webp", "Filtrage en terrasse sous la neige", "Nuit & filtrage", "none"),
            new GalleryPhoto("mission-9.webp", "Sécurisation au pied de la scène", "Événementiel", "tall"),
            new GalleryPhoto("mission-10.webp", "Coordination avec le staff du Delirium Café Amiens", "Événementiel", "wide"),
            new GalleryPhoto("mission-11.webp", "Dispositif complet devant la scène DJ", "Nos équipes", "big"),
            new GalleryPhoto("mission-12.webp", "Partenariat avec le bar Le PLS", "Événementiel", "none"),
            new GalleryPhoto("mission-13.webp", "Fête de la musique : Amiens, Abbeville, Péronne", "Événementiel", "wide"),
            new GalleryPhoto("mission-14.webp", "Avec l'équipe du bar Le PLS", "Événementiel", "none"),
            new GalleryPhoto("mission-15.webp", "Stand sécurisé lors de la fête de la musique", "Événementiel", "none"),
            new GalleryPhoto("mission-16.webp", "Brigade en poste devant la scène Orbit", "Nos équipes", "wide"),
            new GalleryPhoto("mission-17.webp", "Équipe et organisateurs du festival Orbit", "Nos équipes", "none"),
            new GalleryPhoto("mission-18.webp", "Dispositif devant un établissement de nuit", "Nuit & filtrage", "wide"),
            new GalleryPhoto("mission-19.webp", "Gestion de foule en soirée", "Événementiel", "tall"),
            new GalleryPhoto("mission-20.webp", "Patrouille de nuit avec un client", "Nuit & filtrage", "none"),
            new GalleryPhoto("mission-21.webp", "Binôme de surveillance nocturne", "Nuit & filtrage", "tall"),
            new GalleryPhoto("mission-22.webp", "Agent en faction à l'entrée du Rétro", "Nuit & filtrage", "none"),
            new GalleryPhoto("mission-23.webp", "Binôme en poste au Rétro", "Nuit & filtrage", "tall"),
            new GalleryPhoto("mission-24.webp", "Accueil et remise des badges", "Accueil & accréditations", "wide"),
            new GalleryPhoto("mission-25.webp", "Contrôle des accréditations", "Accueil & accréditations", "tall"),
            new GalleryPhoto("mission-26.webp", "Brigade du festival Orbit", "Nos équipes", "none"),
            new GalleryPhoto("mission-27.webp", "Accueil des invités d'un événement professionnel", "Accueil & accréditations", "none"),
            new GalleryPhoto("mission-28.webp", "Événement d'entreprise", "Accueil & accréditations", "wide"),
            new GalleryPhoto("mission-29.webp", "Dispositif lors d'une soirée partenaires", "Accueil & accréditations", "wide"),
            new GalleryPhoto("mission-30.webp", "Agent en poste sous la neige", "Nuit & filtrage", "tall"),
            new GalleryPhoto("mission-31.webp", "Binôme sous la neige", "Nuit & filtrage", "none"),
            new GalleryPhoto("mission-32.webp", "Efficacité", "Nos équipes", "none"),
            new GalleryPhoto("mission-33.webp", "Sérieux", "Nos équipes", "none"),
            new GalleryPhoto("mission-34.webp", "Qualité", "Nos équipes", "none"),
            new GalleryPhoto("mission-35.webp", "Rigueur", "Nos équipes", "none"),
            new GalleryPhoto("mission-36.webp", "Rigueur, même dans le froid", "Nos équipes", "none"),
            new GalleryPhoto("mission-37.webp", "Professionnalisme", "Nos équipes", "none"),
            new GalleryPhoto("mission-38.webp", "Surveillance de rue un soir de neige", "Nuit & filtrage", "tall"),
            new GalleryPhoto("mission-39.webp", "#JB Sécurité", "Nos équipes", "none"),
            new GalleryPhoto("mission-40.webp", "Remise des accréditations", "Accueil & accréditations", "tall"),
            new GalleryPhoto("mission-41.webp", "Poste extérieur en plein hiver", "Nuit & filtrage", "tall"),
            new GalleryPhoto("mission-42.webp", "Contrôle d'accès sous la neige", "Nuit & filtrage", "none"),
            new GalleryPhoto("mission-43.webp", "Toujours présent", "Nos équipes", "none")
    );

    private final MediaAssetRepository mediaAssetRepository;

    public GalleryMediaSeeder(MediaAssetRepository mediaAssetRepository) {
        this.mediaAssetRepository = mediaAssetRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!mediaAssetRepository.existsByLegacyAssetTrue()) {
            Instant base = Instant.now().minus(PHOTOS.size() + 1, ChronoUnit.MINUTES);
            int i = 0;
            for (GalleryPhoto photo : PHOTOS) {
                MediaAsset asset = new MediaAsset();
                asset.setStoredFileName(photo.fileName());
                asset.setOriginalFileName(photo.fileName());
                asset.setAltText(photo.caption());
                asset.setCategory(photo.category());
                asset.setContentType("image/webp");
                asset.setLegacyAsset(true);
                asset.setInGallery(true);
                asset.setGallerySize("none".equals(photo.size()) ? null : photo.size());
                asset.setCreatedAt(base.plus(i, ChronoUnit.MINUTES));

                int[] dims = readDimensions(photo.fileName());
                asset.setSizeBytes(dims[2]);
                asset.setWidth(dims[0] > 0 ? dims[0] : null);
                asset.setHeight(dims[1] > 0 ? dims[1] : null);

                mediaAssetRepository.save(asset);
                i++;
            }
        }

        backfillFeaturedFromGallerySize();
    }

    /**
     * Initialise une seule fois la sélection « mises en avant » à partir des photos qui avaient
     * déjà un format de tuile particulier (big/wide/tall) dans la mosaïque d'origine, pour que
     * l'admin les retrouve pré-sélectionnées au lieu d'une zone vide. Ne s'exécute que si aucune
     * photo n'est encore marquée comme mise en avant (laisse ensuite la main à l'admin).
     */
    private void backfillFeaturedFromGallerySize() {
        if (mediaAssetRepository.existsByFeaturedTrue()) {
            return;
        }

        List<MediaAsset> candidates = mediaAssetRepository.findAll().stream()
                .filter(a -> a.getGallerySize() != null)
                .sorted(java.util.Comparator.comparing(MediaAsset::getCreatedAt))
                .toList();

        int order = 0;
        for (MediaAsset asset : candidates) {
            asset.setFeatured(true);
            asset.setFeaturedOrder(order++);
            mediaAssetRepository.save(asset);
        }
    }

    /** {width, height, sizeBytes} — width/height restent à 0 si le format n'est pas décodable par ImageIO (webp). */
    private int[] readDimensions(String fileName) {
        Resource resource = new ClassPathResource("static/assets/images/" + fileName);
        try (InputStream in = resource.getInputStream()) {
            byte[] bytes = in.readAllBytes();
            BufferedImage image = ImageIO.read(new java.io.ByteArrayInputStream(bytes));
            int width = image != null ? image.getWidth() : 0;
            int height = image != null ? image.getHeight() : 0;
            return new int[]{width, height, bytes.length};
        } catch (IOException e) {
            return new int[]{0, 0, 0};
        }
    }
}
