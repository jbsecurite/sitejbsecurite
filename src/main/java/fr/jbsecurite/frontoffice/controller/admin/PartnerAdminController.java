package fr.jbsecurite.frontoffice.controller.admin;

import fr.jbsecurite.frontoffice.model.Partner;
import fr.jbsecurite.frontoffice.repository.PartnerRepository;
import fr.jbsecurite.frontoffice.service.PartnerService;

import fr.jbsecurite.frontoffice.repository.ImageSlotRepository;
import fr.jbsecurite.frontoffice.exception.InvalidMediaException;
import fr.jbsecurite.frontoffice.model.MediaAsset;
import fr.jbsecurite.frontoffice.repository.MediaAssetRepository;
import fr.jbsecurite.frontoffice.service.MediaStorageService;
import fr.jbsecurite.frontoffice.model.StoredFile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Instant;
import java.util.List;

/**
 * Écran « Partenaires » de la médiathèque : ajouter un partenaire (nom, site,
 * logo + cadrage rond), retoucher son cadrage, le supprimer. Le bandeau
 * défilant de la page d'accueil n'apparaît que s'il existe au moins un
 * partenaire : tant que la liste est vide, le site public est inchangé.
 */
@Controller
@RequestMapping("/admin/medias/partenaires")
public class PartnerAdminController {

    private static final String REDIRECT = "redirect:/admin/medias/partenaires";
    /** Catégorie des logos : ils restent hors de la Galerie Photo (gérés depuis cet écran). */
    public static final String LOGO_CATEGORY = "Logos Partenaires";

    private final PartnerRepository partnerRepository;
    private final MediaAssetRepository mediaRepository;
    private final ImageSlotRepository slotRepository;
    private final MediaStorageService storageService;
    private final long maxSizeBytes;

    public PartnerAdminController(PartnerRepository partnerRepository,
                                   MediaAssetRepository mediaRepository,
                                   ImageSlotRepository slotRepository,
                                   MediaStorageService storageService,
                                   @Value("${app.media.max-size-bytes}") long maxSizeBytes) {
        this.partnerRepository = partnerRepository;
        this.mediaRepository = mediaRepository;
        this.slotRepository = slotRepository;
        this.storageService = storageService;
        this.maxSizeBytes = maxSizeBytes;
    }

    @GetMapping
    public String list(Model model) {
        List<Partner> partners = partnerRepository.findAllByOrderByPositionAscIdAsc();
        model.addAttribute("partners", partners.stream().map(PartnerService::toView).toList());
        model.addAttribute("maxSizeMb", maxSizeBytes / (1024 * 1024));
        model.addAttribute("minZoom", PartnerService.MIN_ZOOM);
        model.addAttribute("maxZoom", PartnerService.MAX_ZOOM);
        model.addAttribute("maxOffset", PartnerService.MAX_OFFSET);
        model.addAttribute("minOffset", -PartnerService.MAX_OFFSET);
        model.addAttribute("activeKey", "medias-partenaires");
        return "admin/medias-partenaires";
    }

    @PostMapping("/ajouter")
    public String add(@RequestParam String name,
                       @RequestParam(required = false) String websiteUrl,
                       @RequestParam MultipartFile file,
                       @RequestParam(required = false) Double zoom,
                       @RequestParam(required = false) Double offsetX,
                       @RequestParam(required = false) Double offsetY,
                       RedirectAttributes redirectAttributes) {
        if (name == null || name.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "Le nom du partenaire est obligatoire.");
            return REDIRECT;
        }

        String site = normalizeWebsite(websiteUrl);
        if (site == null && websiteUrl != null && !websiteUrl.isBlank()) {
            redirectAttributes.addFlashAttribute("error",
                    "L'adresse du site doit commencer par http:// ou https://.");
            return REDIRECT;
        }

        MediaAsset logo;
        try {
            logo = saveLogo(file, name.trim());
        } catch (InvalidMediaException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return REDIRECT;
        }

        int nextPosition = partnerRepository.findAllByOrderByPositionAscIdAsc().stream()
                .mapToInt(Partner::getPosition)
                .max().orElse(-1) + 1;

        Partner partner = new Partner();
        partner.setName(name.trim());
        partner.setWebsiteUrl(site);
        partner.setLogo(logo);
        applyFraming(partner, zoom, offsetX, offsetY);
        partner.setPosition(nextPosition);
        partner.setCreatedAt(Instant.now());
        partnerRepository.save(partner);

        redirectAttributes.addFlashAttribute("success", "Partenaire « " + partner.getName() + " » ajouté.");
        return REDIRECT;
    }

    /** Retouche du nom, du site et du cadrage rond, sans retéléverser le logo. */
    @PostMapping("/{partnerId}/modifier")
    public String update(@PathVariable Long partnerId,
                          @RequestParam String name,
                          @RequestParam(required = false) String websiteUrl,
                          @RequestParam(required = false) Double zoom,
                          @RequestParam(required = false) Double offsetX,
                          @RequestParam(required = false) Double offsetY,
                          RedirectAttributes redirectAttributes) {
        Partner partner = partnerRepository.findById(partnerId).orElse(null);
        if (partner == null) {
            redirectAttributes.addFlashAttribute("error", "Partenaire introuvable.");
            return REDIRECT;
        }
        if (name == null || name.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "Le nom du partenaire est obligatoire.");
            return REDIRECT;
        }

        String site = normalizeWebsite(websiteUrl);
        if (site == null && websiteUrl != null && !websiteUrl.isBlank()) {
            redirectAttributes.addFlashAttribute("error",
                    "L'adresse du site doit commencer par http:// ou https://.");
            return REDIRECT;
        }

        partner.setName(name.trim());
        partner.setWebsiteUrl(site);
        applyFraming(partner, zoom, offsetX, offsetY);
        partnerRepository.save(partner);

        redirectAttributes.addFlashAttribute("success", "Partenaire « " + partner.getName() + " » mis à jour.");
        return REDIRECT;
    }

    @PostMapping("/{partnerId}/supprimer")
    public String delete(@PathVariable Long partnerId, RedirectAttributes redirectAttributes) {
        Partner partner = partnerRepository.findById(partnerId).orElse(null);
        if (partner == null) {
            redirectAttributes.addFlashAttribute("error", "Partenaire introuvable.");
            return REDIRECT;
        }

        MediaAsset logo = partner.getLogo();
        String name = partner.getName();
        partnerRepository.delete(partner);
        partnerRepository.flush();

        // Le logo n'a d'intérêt que pour ce partenaire : on libère le fichier,
        // sauf s'il est (ré)utilisé ailleurs ou s'il fait partie du dépôt.
        if (logo != null && !logo.isLegacyAsset()
                && !partnerRepository.existsByLogoId(logo.getId())
                && !slotRepository.existsByCurrentMediaId(logo.getId())) {
            storageService.delete(logo.getStoredFileName());
            mediaRepository.delete(logo);
        }

        redirectAttributes.addFlashAttribute("success", "Partenaire « " + name + " » supprimé.");
        return REDIRECT;
    }

    private void applyFraming(Partner partner, Double zoom, Double offsetX, Double offsetY) {
        partner.setLogoZoom(PartnerService.clamp(zoom == null ? 1.0 : zoom,
                PartnerService.MIN_ZOOM, PartnerService.MAX_ZOOM));
        partner.setLogoOffsetX(PartnerService.clamp(offsetX == null ? 0.0 : offsetX,
                -PartnerService.MAX_OFFSET, PartnerService.MAX_OFFSET));
        partner.setLogoOffsetY(PartnerService.clamp(offsetY == null ? 0.0 : offsetY,
                -PartnerService.MAX_OFFSET, PartnerService.MAX_OFFSET));
    }

    private MediaAsset saveLogo(MultipartFile file, String partnerName) {
        StoredFile stored = storageService.store(file);

        MediaAsset asset = new MediaAsset();
        asset.setStoredFileName(stored.fileName());
        asset.setOriginalFileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : stored.fileName());
        asset.setAltText("Logo du partenaire " + partnerName);
        asset.setCategory(LOGO_CATEGORY);
        asset.setContentType(stored.contentType());
        asset.setSizeBytes(stored.sizeBytes());
        asset.setWidth(stored.width());
        asset.setHeight(stored.height());
        // Un logo de partenaire n'a rien à faire dans la galerie photo publique.
        asset.setInGallery(false);
        asset.setCreatedAt(Instant.now());

        return mediaRepository.save(asset);
    }

    /** N'accepte qu'une URL http(s) : pas de javascript: dans un href public. */
    private static String normalizeWebsite(String websiteUrl) {
        if (websiteUrl == null || websiteUrl.isBlank()) {
            return null;
        }
        String trimmed = websiteUrl.trim();
        String lower = trimmed.toLowerCase(java.util.Locale.ROOT);
        return lower.startsWith("http://") || lower.startsWith("https://") ? trimmed : null;
    }
}
