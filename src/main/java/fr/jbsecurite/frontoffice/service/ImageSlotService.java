package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.model.ImageSlot;
import fr.jbsecurite.frontoffice.model.MediaAsset;
import fr.jbsecurite.frontoffice.model.MediaCrop;
import fr.jbsecurite.frontoffice.model.SlotImage;
import fr.jbsecurite.frontoffice.repository.ImageSlotRepository;

import org.springframework.stereotype.Service;

@Service
public class ImageSlotService {

    private final ImageSlotRepository slotRepository;

    public ImageSlotService(ImageSlotRepository slotRepository) {
        this.slotRepository = slotRepository;
    }

    /**
     * Résout l'image à afficher pour un emplacement donné. Ne plante jamais :
     * si l'emplacement est inconnu ou n'a pas d'image assignée, l'image de
     * repli fournie par l'appelant (la vraie photo d'origine du site) est
     * utilisée.
     */
    public SlotImage resolve(String slug, String fallbackUrl, String fallbackAltText) {
        return slotRepository.findBySlug(slug)
                // Le cadrage appartient à l'emplacement : il vaut aussi bien pour la
                // photo téléversée que pour la photo d'origine du site.
                .map(slot -> slot.getCurrentMedia() != null
                        ? new SlotImage(publicUrl(slot.getCurrentMedia()), slot.getCurrentMedia().getAltText(),
                                false, slot.getCropStyle())
                        : new SlotImage(fallbackUrl, fallbackAltText, true, slot.getCropStyle()))
                .orElseGet(() -> new SlotImage(fallbackUrl, fallbackAltText, true, MediaCrop.DEFAULT_STYLE));
    }

    /** Texte propre à l'emplacement, ou le texte d'origine fourni par l'appelant. */
    public String text(String slug, String fallbackText) {
        return slotRepository.findBySlug(slug)
                .map(ImageSlot::getDescription)
                .filter(text -> !text.isBlank())
                .orElse(fallbackText);
    }

    /** Titre propre à l'emplacement, ou le titre d'origine fourni par l'appelant. */
    public String title(String slug, String fallbackTitle) {
        return slotRepository.findBySlug(slug)
                .map(ImageSlot::getTitle)
                .filter(title -> !title.isBlank())
                .orElse(fallbackTitle);
    }

    /**
     * URL publique d'un média : les photos du fonds d'origine restent servies
     * depuis /assets/images/ (classpath statique), les téléversements depuis
     * /media/ (dossier app.media.upload-dir).
     */
    public static String publicUrl(MediaAsset media) {
        return (media.isLegacyAsset() ? "/assets/images/" : "/media/") + media.getStoredFileName();
    }
}
