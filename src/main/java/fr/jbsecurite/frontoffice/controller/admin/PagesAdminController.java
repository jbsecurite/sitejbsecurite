package fr.jbsecurite.frontoffice.controller.admin;

import fr.jbsecurite.frontoffice.model.HomeContent;
import fr.jbsecurite.frontoffice.model.PageTextSchema;
import fr.jbsecurite.frontoffice.model.PageTextSchemas;
import fr.jbsecurite.frontoffice.model.PublicationHistoryEntry;
import fr.jbsecurite.frontoffice.service.HomeContentPresenter;
import fr.jbsecurite.frontoffice.service.HomeContentValidator;
import fr.jbsecurite.frontoffice.service.PageContentService;
import fr.jbsecurite.frontoffice.service.PageTextPresenter;
import fr.jbsecurite.frontoffice.service.PageTextService;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.jbsecurite.frontoffice.repository.ImageSlotRepository;
import fr.jbsecurite.frontoffice.seeder.ImageSlotSeeder;
import fr.jbsecurite.frontoffice.service.ImageSlotService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/admin/pages")
public class PagesAdminController {

    private final PageContentService pageContentService;
    private final HomeContentValidator validator;
    private final HomeContentPresenter presenter;
    private final ImageSlotService imageSlotService;
    private final ImageSlotRepository imageSlotRepository;
    private final PageTextService pageTextService;
    private final PageTextPresenter pageTextPresenter;
    private final ObjectMapper objectMapper;

    private static final TypeReference<Map<String, String>> TEXTS = new TypeReference<>() {
    };

    public PagesAdminController(PageContentService pageContentService,
                                 HomeContentValidator validator,
                                 HomeContentPresenter presenter,
                                 ImageSlotService imageSlotService,
                                 ImageSlotRepository imageSlotRepository,
                                 PageTextService pageTextService,
                                 PageTextPresenter pageTextPresenter,
                                 ObjectMapper objectMapper) {
        this.pageContentService = pageContentService;
        this.validator = validator;
        this.presenter = presenter;
        this.imageSlotService = imageSlotService;
        this.imageSlotRepository = imageSlotRepository;
        this.pageTextService = pageTextService;
        this.pageTextPresenter = pageTextPresenter;
        this.objectMapper = objectMapper;
    }

    @GetMapping
    public String editor(@RequestParam(name = "onglet", required = false) String onglet, Model model) {
        model.addAttribute("activeTab", onglet != null && PageTextService.supports(onglet) ? onglet : PageContentService.ACCUEIL_SLUG);
        model.addAttribute("textPages", PageTextSchemas.ALL.stream()
                .map(schema -> new TextPageView(schema, pageTextService.getDraft(schema.slug())))
                .toList());

        HomeContent draft = pageContentService.getDraft(PageContentService.ACCUEIL_SLUG);
        model.addAttribute("draftContentJson", pageContentService.toJsonForScriptEmbedding(draft));
        model.addAttribute("heroImage", imageSlotService.resolve(
                draft.hero().heroImageSlot(),
                HomeContentPresenter.HERO_IMAGE_SLOT_FALLBACK_URL,
                HomeContentPresenter.HERO_IMAGE_SLOT_FALLBACK_ALT));
        imageSlotRepository.findBySlug(ImageSlotSeeder.HERO_ACCUEIL_SLUG)
                .ifPresent(slot -> model.addAttribute("heroSlotId", slot.getId()));
        return "admin/pages";
    }

    /** Une page de l'éditeur et les textes de son brouillon, pour le formulaire. */
    public record TextPageView(PageTextSchema schema, Map<String, String> texts) {
    }

    @PostMapping("/{slug}/draft")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> saveDraft(@PathVariable String slug, @RequestBody JsonNode body) {
        Instant savedAt;
        if (PageTextService.supports(slug)) {
            savedAt = pageTextService.saveDraft(slug, objectMapper.convertValue(body, TEXTS));
        } else {
            savedAt = pageContentService.saveDraft(slug, objectMapper.convertValue(body, HomeContent.class));
        }
        return ResponseEntity.ok(Map.of("savedAt", savedAt.toString()));
    }

    @GetMapping("/{slug}/preview")
    public String preview(@PathVariable String slug, Model model) {
        model.addAttribute("previewMode", true);
        Optional<PageTextSchema> textPage = PageTextSchemas.find(slug);
        if (textPage.isPresent()) {
            pageTextPresenter.populateModel(model, slug, pageTextService.getDraft(slug));
            return textPage.get().view();
        }
        model.addAttribute("presentationImage", imageSlotService.resolve(
                ImageSlotSeeder.ACCUEIL_PRESENTATION_SLUG,
                ImageSlotSeeder.ACCUEIL_PRESENTATION_FALLBACK_URL,
                ImageSlotSeeder.ACCUEIL_PRESENTATION_FALLBACK_ALT));
        presenter.populateModel(model, pageContentService.getDraft(slug));
        return "index";
    }

    @PostMapping("/{slug}/publish")
    public String publish(@PathVariable String slug, RedirectAttributes redirectAttributes) {
        if (PageTextService.supports(slug)) {
            List<String> errors = pageTextService.validate(slug, pageTextService.getDraft(slug));
            if (!errors.isEmpty()) {
                redirectAttributes.addFlashAttribute("publishErrors", errors);
            } else {
                pageTextService.publish(slug);
                redirectAttributes.addFlashAttribute("publishSuccess", "La page « "
                        + PageTextSchemas.find(slug).orElseThrow().label() + " » a été publiée en direct.");
            }
            return editorRedirect(slug);
        }

        HomeContent draft = pageContentService.getDraft(slug);
        List<String> errors = validator.validate(draft);

        if (!errors.isEmpty()) {
            redirectAttributes.addFlashAttribute("publishErrors", errors);
            return "redirect:/admin/pages";
        }

        pageContentService.publish(slug);
        redirectAttributes.addFlashAttribute("publishSuccess", "La page a été publiée en direct.");
        return "redirect:/admin/pages";
    }

    @GetMapping("/{slug}/historique")
    public String historique(@PathVariable String slug, Model model) {
        model.addAttribute("slug", slug);
        model.addAttribute("entries", pageContentService.history(slug).stream()
                .map(entry -> new HistoryEntryView(entry.getId(), entry.getPublishedAt(), h1PreviewOf(entry)))
                .toList());
        return "admin/pages-historique";
    }

    private String h1PreviewOf(PublicationHistoryEntry entry) {
        try {
            if (PageTextService.supports(entry.getPageSlug())) {
                return pageTextService.headline(entry.getPageSlug(), entry);
            }
            return pageContentService.readHistoryEntry(entry).hero().titleH1();
        } catch (Exception e) {
            return "(contenu illisible)";
        }
    }

    public record HistoryEntryView(Long id, java.time.Instant publishedAt, String h1Preview) {
    }

    @PostMapping("/{slug}/historique/{historyId}/restaurer")
    public String restaurer(@PathVariable String slug, @PathVariable Long historyId, RedirectAttributes redirectAttributes) {
        pageContentService.restoreToDraft(slug, historyId);
        redirectAttributes.addFlashAttribute("publishSuccess", "Version restaurée dans le brouillon.");
        return editorRedirect(slug);
    }

    /** Retour à l'éditeur, sur l'onglet de la page concernée. */
    private static String editorRedirect(String slug) {
        return PageTextService.supports(slug) ? "redirect:/admin/pages?onglet=" + slug : "redirect:/admin/pages";
    }
}
