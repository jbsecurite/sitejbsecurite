package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.model.Partner;
import fr.jbsecurite.frontoffice.model.PartnerView;
import fr.jbsecurite.frontoffice.repository.PartnerRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

/**
 * Lecture des partenaires pour l'affichage (page publique comme back-office).
 */
@Service
public class PartnerService {

    /** Bornes du cadrage : au-delà, la pastille se viderait d'un côté. */
    public static final double MIN_ZOOM = 1.0;
    public static final double MAX_ZOOM = 3.0;
    public static final double MAX_OFFSET = 50.0;

    private final PartnerRepository partnerRepository;

    public PartnerService(PartnerRepository partnerRepository) {
        this.partnerRepository = partnerRepository;
    }

    public List<PartnerView> findAllForDisplay() {
        return partnerRepository.findAllByOrderByPositionAscIdAsc().stream()
                .map(PartnerService::toView)
                .toList();
    }

    public static PartnerView toView(Partner partner) {
        double zoom = clamp(partner.getLogoZoom(), MIN_ZOOM, MAX_ZOOM);
        double offsetX = clamp(partner.getLogoOffsetX(), -MAX_OFFSET, MAX_OFFSET);
        double offsetY = clamp(partner.getLogoOffsetY(), -MAX_OFFSET, MAX_OFFSET);
        return new PartnerView(
                partner.getId(),
                partner.getName(),
                partner.getWebsiteUrl(),
                ImageSlotService.publicUrl(partner.getLogo()),
                partner.getLogo().getAltText(),
                zoom, offsetX, offsetY,
                logoStyle(zoom, offsetX, offsetY));
    }

    /** Le cadrage rond : un simple recadrage CSS, le fichier d'origine reste intact. */
    public static String logoStyle(double zoom, double offsetX, double offsetY) {
        return String.format(Locale.ROOT, "transform:translate(%.2f%%, %.2f%%) scale(%.2f)", offsetX, offsetY, zoom);
    }

    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
