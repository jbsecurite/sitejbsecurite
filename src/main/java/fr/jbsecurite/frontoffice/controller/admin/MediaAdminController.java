package fr.jbsecurite.frontoffice.controller.admin;

import fr.jbsecurite.frontoffice.exception.InvalidMediaException;
import fr.jbsecurite.frontoffice.model.ImageSlot;
import fr.jbsecurite.frontoffice.model.MediaAsset;
import fr.jbsecurite.frontoffice.model.MediaCrop;
import fr.jbsecurite.frontoffice.model.StoredFile;
import fr.jbsecurite.frontoffice.repository.ImageSlotRepository;
import fr.jbsecurite.frontoffice.repository.MediaAssetRepository;
import fr.jbsecurite.frontoffice.service.MediaStorageService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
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
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/medias")
public class MediaAdminController {

    private static final String[] CATEGORY_COLORS = {
            "bg-certified-green text-white",
            "bg-secondary text-white",
            "bg-primary-container text-white",
            "bg-badge-gold text-white",
            "bg-[#7C3AED] text-white",
            "bg-[#0E7490] text-white",
    };
    private static final String UNCATEGORIZED_LABEL = "Bibliothèque générale";
    private static final int MAX_FEATURED = 10;

    private final ImageSlotRepository slotRepository;
    private final MediaAssetRepository mediaRepository;
    private final MediaStorageService storageService;
    private final long maxSizeBytes;

    public MediaAdminController(ImageSlotRepository slotRepository,
                                 MediaAssetRepository mediaRepository,
                                 MediaStorageService storageService,
                                 @Value("${app.media.max-size-bytes}") long maxSizeBytes) {
        this.slotRepository = slotRepository;
        this.mediaRepository = mediaRepository;
        this.storageService = storageService;
        this.maxSizeBytes = maxSizeBytes;
    }

    @GetMapping
    public String list(Model model) {
        List<MediaAsset> allMedia = mediaRepository.findAll();
        // Les logos partenaires se gèrent depuis l'écran « Partenaires » : ils n'apparaissent pas dans la Galerie Photo.
        List<MediaAsset> library = new java.util.ArrayList<>(allMedia.stream()
                .filter(asset -> !PartnerAdminController.LOGO_CATEGORY.equals(asset.getCategory()))
                .toList());
        library.sort(Comparator.comparing(MediaAsset::getCreatedAt).reversed());
        model.addAttribute("mediaAssets", library);
        // Ne garder que celles réellement visibles côté site public : une photo mise en avant
        // mais masquée de la galerie (inGallery=false) ne doit pas apparaître ici non plus.
        // Emplacements fixes : featuredOrder = numéro d'emplacement (0..MAX_FEATURED-1).
        // Une photo supprimée ou retirée laisse son emplacement vide, prêt à être rempli.
        List<MediaAsset> featuredSlots = featuredSlots();
        model.addAttribute("featuredSlots", featuredSlots);
        model.addAttribute("featuredAssets", featuredSlots.stream().filter(java.util.Objects::nonNull).toList());
        model.addAttribute("maxFeatured", MAX_FEATURED);

        Map<String, Long> categoryCounts = new LinkedHashMap<>();
        Map<Long, String> categoryColors = new LinkedHashMap<>();
        Map<Long, String> categoryLabels = new LinkedHashMap<>();
        Map<Long, Integer> usageCounts = new LinkedHashMap<>();
        Map<Long, String> usageBadges = new LinkedHashMap<>();

        for (MediaAsset asset : library) {
            String label = asset.getCategory() == null || asset.getCategory().isBlank() ? UNCATEGORIZED_LABEL : asset.getCategory();
            categoryCounts.merge(label, 1L, Long::sum);
            categoryColors.put(asset.getId(), CATEGORY_COLORS[Math.floorMod(label.hashCode(), CATEGORY_COLORS.length)]);
            categoryLabels.put(asset.getId(), label);

            List<ImageSlot> usedBy = slotRepository.findByCurrentMediaId(asset.getId());
            usageCounts.put(asset.getId(), usedBy.size());
            usageBadges.put(asset.getId(), usedBy.size() + (usedBy.size() > 1 ? " Pages" : " Page"));
        }

        model.addAttribute("categoryCounts", categoryCounts);
        model.addAttribute("categoryColors", categoryColors);
        model.addAttribute("categoryLabels", categoryLabels);
        model.addAttribute("usageCounts", usageCounts);
        model.addAttribute("usageBadges", usageBadges);

        Map<Long, Boolean> galleryFlags = new LinkedHashMap<>();
        Map<Long, String> assetUrls = new LinkedHashMap<>();
        for (MediaAsset asset : library) {
            galleryFlags.put(asset.getId(), asset.isInGallery());
            assetUrls.put(asset.getId(), (asset.isLegacyAsset() ? "/assets/images/" : "/media/") + asset.getStoredFileName());
        }
        model.addAttribute("galleryFlags", galleryFlags);
        model.addAttribute("assetUrls", assetUrls);

        long usedBytes = allMedia.stream().mapToLong(MediaAsset::getSizeBytes).sum();
        long quotaBytes = usedBytes + storageService.usableSpaceBytes();
        model.addAttribute("usedMb", Math.round(usedBytes / (1024.0 * 1024.0) * 10) / 10.0);
        model.addAttribute("quotaMb", Math.round(quotaBytes / (1024.0 * 1024.0) * 10) / 10.0);
        model.addAttribute("usedPercent", quotaBytes == 0 ? 0 : Math.min(100, Math.round(usedBytes * 100.0 / quotaBytes)));
        model.addAttribute("maxSizeMb", maxSizeBytes / (1024 * 1024));
        model.addAttribute("maxVideoSizeMb", storageService.maxVideoSizeBytes() / (1024 * 1024));
        model.addAttribute("minZoom", MediaCrop.MIN_ZOOM);
        model.addAttribute("maxZoom", MediaCrop.MAX_ZOOM);

        return "admin/medias";
    }

    @PostMapping("/{slotId}/remplacer")
    public String replaceSlotImage(@PathVariable Long slotId,
                                    @RequestParam MultipartFile file,
                                    @RequestParam String altText,
                                    @RequestParam(required = false) String category,
                                    @RequestParam(required = false) Double cropFocusX,
                                    @RequestParam(required = false) Double cropFocusY,
                                    @RequestParam(required = false) Double cropZoom,
                                    @RequestParam(required = false) String redirectTo,
                                    RedirectAttributes redirectAttributes) {
        String target = resolveRedirect(redirectTo);

        ImageSlot slot = slotRepository.findById(slotId).orElse(null);
        if (slot == null) {
            redirectAttributes.addFlashAttribute("error", "Emplacement introuvable.");
            return target;
        }

        if (altText == null || altText.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "Le texte alternatif est obligatoire.");
            return target;
        }

        try {
            MediaAsset asset = saveUpload(file, false, altText, category, cropFocusX, cropFocusY, cropZoom);
            slot.setCurrentMedia(asset);
            // Le cadrage réglé dans le formulaire vaut pour cet emplacement.
            MediaCrop.apply(slot, cropFocusX, cropFocusY, cropZoom);
            slot.setUpdatedAt(Instant.now());
            slotRepository.save(slot);
            redirectAttributes.addFlashAttribute("success", "Image remplacée pour « " + slot.getLabel() + " ».");
        } catch (InvalidMediaException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return target;
    }

    /**
     * Destination après un remplacement d'image. Liste blanche volontaire : seuls
     * l'éditeur de pages et les écrans de la médiathèque sont acceptés, toute
     * autre valeur retombe sur /admin/medias (pas de redirection ouverte).
     */
    private static String resolveRedirect(String redirectTo) {
        if ("/admin/pages".equals(redirectTo)) {
            return "redirect:/admin/pages";
        }
        if (redirectTo != null && redirectTo.startsWith("/admin/medias/")) {
            return MediaSectionsAdminController.redirectFor(redirectTo.substring("/admin/medias/".length()));
        }
        return "redirect:/admin/medias";
    }

    @PostMapping("/televerser")
    public String uploadToLibrary(@RequestParam MultipartFile file,
                                   @RequestParam String altText,
                                   @RequestParam(required = false) String category,
                                   @RequestParam(required = false) Boolean gallery,
                                   @RequestParam(required = false) Double cropFocusX,
                                   @RequestParam(required = false) Double cropFocusY,
                                   @RequestParam(required = false) Double cropZoom,
                                   RedirectAttributes redirectAttributes) {
        if (altText == null || altText.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "Le texte alternatif est obligatoire.");
            return "redirect:/admin/medias";
        }

        try {
            MediaAsset asset = saveUpload(file, true, altText, category, cropFocusX, cropFocusY, cropZoom);
            asset.setInGallery(Boolean.TRUE.equals(gallery));
            mediaRepository.save(asset);
            String kind = asset.isVideo() ? "Vidéo ajoutée" : "Image ajoutée";
            redirectAttributes.addFlashAttribute("success", Boolean.TRUE.equals(gallery)
                    ? kind + " à la médiathèque et à la galerie photo publique."
                    : kind + " à la médiathèque.");
        } catch (InvalidMediaException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/admin/medias";
    }

    @PostMapping("/{mediaId}/galerie")
    public String toggleGallery(@PathVariable Long mediaId, RedirectAttributes redirectAttributes) {
        MediaAsset asset = mediaRepository.findById(mediaId).orElse(null);
        if (asset == null) {
            redirectAttributes.addFlashAttribute("error", "Image introuvable.");
            return "redirect:/admin/medias";
        }

        asset.setInGallery(!asset.isInGallery());
        mediaRepository.save(asset);
        redirectAttributes.addFlashAttribute("success", asset.isInGallery()
                ? "Image ajoutée à la galerie photo publique."
                : "Image retirée de la galerie photo publique.");

        return "redirect:/admin/medias";
    }

    @PostMapping("/{mediaId}/vedette")
    public ResponseEntity<Void> addToFeatured(@PathVariable Long mediaId) {
        MediaAsset asset = mediaRepository.findById(mediaId).orElse(null);
        if (asset == null) {
            return ResponseEntity.notFound().build();
        }

        List<MediaAsset> slots = featuredSlots();
        if (slotOf(slots, asset.getId()) >= 0) {
            return ResponseEntity.ok().build();
        }
        int freeSlot = slots.indexOf(null);
        if (freeSlot < 0) {
            return ResponseEntity.status(409).build();
        }

        // Premier emplacement libre (celui laissé vide par une suppression, par exemple).
        asset.setFeatured(true);
        asset.setFeaturedOrder(freeSlot);
        // Être mise en avant implique d'être visible dans la galerie publique.
        asset.setInGallery(true);
        mediaRepository.save(asset);

        return ResponseEntity.ok().build();
    }

    /**
     * Bouton « Promouvoir » d'une carte : ajoute directement la photo aux
     * « Photos mises en avant dans la galerie », sans glisser-déposer.
     */
    @PostMapping("/{mediaId}/promouvoir")
    public String promote(@PathVariable Long mediaId, RedirectAttributes redirectAttributes) {
        int status = addToFeatured(mediaId).getStatusCode().value();
        if (status == 404) {
            redirectAttributes.addFlashAttribute("error", "Image introuvable.");
        } else if (status == 409) {
            redirectAttributes.addFlashAttribute("error",
                    "Vous ne pouvez pas mettre en avant plus de " + MAX_FEATURED + " photos. Retirez-en une avant d'en ajouter une autre.");
        } else {
            redirectAttributes.addFlashAttribute("success", "Photo ajoutée aux photos mises en avant dans la galerie.");
        }
        return "redirect:/admin/medias";
    }

    @PostMapping("/{mediaId}/retirer-vedette")
    public ResponseEntity<Void> removeFromFeatured(@PathVariable Long mediaId) {
        MediaAsset asset = mediaRepository.findById(mediaId).orElse(null);
        if (asset == null) {
            return ResponseEntity.notFound().build();
        }

        asset.setFeatured(false);
        asset.setFeaturedOrder(null);
        mediaRepository.save(asset);

        return ResponseEntity.ok().build();
    }

    /**
     * Dépose une photo dans l'emplacement {@code slot} des photos mises en avant.
     * Emplacement vide : la photo s'y place. Emplacement occupé : si la photo venait
     * d'un autre emplacement, les deux s'échangent ; sinon l'ancienne repart dans
     * la médiathèque (elle reste dans la galerie publique, simplement plus en avant).
     */
    /**
     * Bouton « supprimer » d'une carte mise en avant : sort la photo de la sélection
     * (son emplacement reste vide) sans supprimer le fichier ni toucher aux autres
     * pages ou articles qui l'utilisent.
     */
    @PostMapping("/{mediaId}/sortir-vedette")
    public String removeFromFeaturedAndRedirect(@PathVariable Long mediaId, RedirectAttributes redirectAttributes) {
        if (removeFromFeatured(mediaId).getStatusCode().value() == 404) {
            redirectAttributes.addFlashAttribute("error", "Image introuvable.");
        } else {
            redirectAttributes.addFlashAttribute("success",
                    "Photo retirée des photos mises en avant. Elle reste dans la médiathèque et sur les autres pages.");
        }
        return "redirect:/admin/medias";
    }

    @PostMapping("/vedette/emplacement")
    public ResponseEntity<Void> placeInFeaturedSlot(@RequestParam Long id, @RequestParam int slot) {
        if (slot < 0 || slot >= MAX_FEATURED) {
            return ResponseEntity.badRequest().build();
        }
        MediaAsset asset = mediaRepository.findById(id).orElse(null);
        if (asset == null) {
            return ResponseEntity.notFound().build();
        }

        List<MediaAsset> slots = featuredSlots();
        int previousSlot = slotOf(slots, asset.getId());
        MediaAsset occupant = slots.get(slot);
        if (occupant != null && !occupant.getId().equals(asset.getId())) {
            if (previousSlot >= 0) {
                occupant.setFeaturedOrder(previousSlot);
            } else {
                occupant.setFeatured(false);
                occupant.setFeaturedOrder(null);
            }
            mediaRepository.save(occupant);
        }

        asset.setFeatured(true);
        asset.setFeaturedOrder(slot);
        asset.setInGallery(true);
        mediaRepository.save(asset);
        return ResponseEntity.ok().build();
    }

    /**
     * Les MAX_FEATURED emplacements, dans l'ordre ; {@code null} = emplacement vide.
     * Une photo masquée de la galerie publique ne compte pas (emplacement vide).
     * Les anciennes données (numéros hors limites ou en double) sont rangées dans
     * les premiers emplacements libres ; ce qui ne rentre plus est retiré de la sélection.
     */
    private List<MediaAsset> featuredSlots() {
        List<MediaAsset> slots = new java.util.ArrayList<>(java.util.Collections.nCopies(MAX_FEATURED, null));
        List<MediaAsset> misplaced = new java.util.ArrayList<>();
        for (MediaAsset asset : mediaRepository.findByFeaturedTrueOrderByFeaturedOrderAsc()) {
            if (!asset.isInGallery()) {
                continue;
            }
            Integer order = asset.getFeaturedOrder();
            if (order != null && order >= 0 && order < MAX_FEATURED && slots.get(order) == null) {
                slots.set(order, asset);
            } else {
                misplaced.add(asset);
            }
        }
        for (MediaAsset asset : misplaced) {
            int free = slots.indexOf(null);
            if (free >= 0) {
                slots.set(free, asset);
                asset.setFeaturedOrder(free);
            } else {
                asset.setFeatured(false);
                asset.setFeaturedOrder(null);
            }
            mediaRepository.save(asset);
        }
        return slots;
    }

    private static int slotOf(List<MediaAsset> slots, Long mediaId) {
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i) != null && slots.get(i).getId().equals(mediaId)) {
                return i;
            }
        }
        return -1;
    }

    @PostMapping("/vedette/ordre")
    public ResponseEntity<Void> reorderFeatured(@RequestParam String ids) {
        String[] idStrings = ids.isBlank() ? new String[0] : ids.split(",");
        int order = 0;
        for (String idString : idStrings) {
            Long id = Long.valueOf(idString.trim());
            MediaAsset asset = mediaRepository.findById(id).orElse(null);
            if (asset == null) {
                continue;
            }
            if (order < MAX_FEATURED) {
                asset.setFeatured(true);
                asset.setFeaturedOrder(order++);
            } else {
                // Sécurité : au-delà de MAX_FEATURED, on ne garde pas la photo en avant.
                asset.setFeatured(false);
                asset.setFeaturedOrder(null);
            }
            mediaRepository.save(asset);
        }
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{mediaId}/balises")
    public String updateTags(@PathVariable Long mediaId,
                              @RequestParam String altText,
                              @RequestParam(required = false) String category,
                              RedirectAttributes redirectAttributes) {
        MediaAsset asset = mediaRepository.findById(mediaId).orElse(null);
        if (asset == null) {
            redirectAttributes.addFlashAttribute("error", "Image introuvable.");
            return "redirect:/admin/medias";
        }
        if (altText == null || altText.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "Le texte alternatif est obligatoire.");
            return "redirect:/admin/medias";
        }

        asset.setAltText(altText);
        asset.setCategory(category != null && category.isBlank() ? null : category);
        mediaRepository.save(asset);
        redirectAttributes.addFlashAttribute("success", "Balises mises à jour.");

        return "redirect:/admin/medias";
    }

    @PostMapping("/{mediaId}/retirer")
    public String detachFromAllPages(@PathVariable Long mediaId, RedirectAttributes redirectAttributes) {
        List<ImageSlot> usedBy = slotRepository.findByCurrentMediaId(mediaId);
        for (ImageSlot slot : usedBy) {
            slot.setCurrentMedia(null);
            slot.setUpdatedAt(Instant.now());
        }
        slotRepository.saveAll(usedBy);
        redirectAttributes.addFlashAttribute("success", "Image retirée de " + usedBy.size() + " emplacement(s).");

        return "redirect:/admin/medias";
    }

    @PostMapping("/{mediaId}/supprimer")
    public String delete(@PathVariable Long mediaId, RedirectAttributes redirectAttributes) {
        MediaAsset asset = mediaRepository.findById(mediaId).orElse(null);
        if (asset == null) {
            redirectAttributes.addFlashAttribute("error", "Image introuvable.");
            return "redirect:/admin/medias";
        }

        if (slotRepository.existsByCurrentMediaId(mediaId)) {
            redirectAttributes.addFlashAttribute("error",
                    "Impossible de supprimer : cette image est utilisée par un emplacement actif du site.");
            return "redirect:/admin/medias";
        }

        storageService.delete(asset.getStoredFileName());
        mediaRepository.delete(asset);
        redirectAttributes.addFlashAttribute("success", "Image supprimée.");

        return "redirect:/admin/medias";
    }

    /**
     * Reprend le cadrage d'une image déjà en médiathèque, sans retéléverser le
     * fichier : seules les coordonnées du cadre changent.
     */
    @PostMapping("/{mediaId}/cadrage")
    public String updateCrop(@PathVariable Long mediaId,
                              @RequestParam(required = false) Double cropFocusX,
                              @RequestParam(required = false) Double cropFocusY,
                              @RequestParam(required = false) Double cropZoom,
                              @RequestParam(required = false) String redirectTo,
                              RedirectAttributes redirectAttributes) {
        String target = resolveRedirect(redirectTo);

        MediaAsset asset = mediaRepository.findById(mediaId).orElse(null);
        if (asset == null) {
            redirectAttributes.addFlashAttribute("error", "Image introuvable.");
            return target;
        }

        MediaCrop.apply(asset, cropFocusX, cropFocusY, cropZoom);
        mediaRepository.save(asset);
        redirectAttributes.addFlashAttribute("success", "Cadrage mis à jour.");

        return target;
    }

    private MediaAsset saveUpload(MultipartFile file, boolean allowVideo, String altText, String category,
                                   Double cropFocusX, Double cropFocusY, Double cropZoom) {
        StoredFile stored = storageService.store(file, allowVideo);

        MediaAsset asset = new MediaAsset();
        asset.setStoredFileName(stored.fileName());
        asset.setOriginalFileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : stored.fileName());
        asset.setAltText(altText);
        asset.setCategory(category != null && category.isBlank() ? null : category);
        asset.setContentType(stored.contentType());
        asset.setSizeBytes(stored.sizeBytes());
        asset.setWidth(stored.width());
        asset.setHeight(stored.height());
        MediaCrop.apply(asset, cropFocusX, cropFocusY, cropZoom);
        asset.setCreatedAt(Instant.now());

        return mediaRepository.save(asset);
    }
}
