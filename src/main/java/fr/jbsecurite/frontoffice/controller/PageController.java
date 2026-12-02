package fr.jbsecurite.frontoffice.controller;

import fr.jbsecurite.frontoffice.seeder.ImageSlotSeeder;
import fr.jbsecurite.frontoffice.service.ImageSlotService;
import fr.jbsecurite.frontoffice.repository.MediaAssetRepository;
import fr.jbsecurite.frontoffice.service.HomeContentPresenter;
import fr.jbsecurite.frontoffice.model.LegalFooter;
import fr.jbsecurite.frontoffice.service.PageContentService;
import fr.jbsecurite.frontoffice.service.PageTextPresenter;
import fr.jbsecurite.frontoffice.model.PageTextSchema;
import fr.jbsecurite.frontoffice.model.PageTextSchemas;
import fr.jbsecurite.frontoffice.service.PageTextService;
import fr.jbsecurite.frontoffice.model.MediaAsset;
import fr.jbsecurite.frontoffice.controller.admin.PartnerAdminController;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.Comparator;
import java.util.List;

/**
 * Mappe les URLs du site vitrine. Les chemins conservent volontairement le
 * suffixe ".html" afin que les liens internes relatifs (href="nos-prestations.html",
 * src="assets/..."), ainsi que la logique JS de assets/js/main.js qui lit
 * location.pathname (voir currentFile() et la mise en surbrillance data-nav),
 * continuent de fonctionner sans aucune modification.
 *
 * Les méthodes renvoient uniquement le nom de vue SANS extension : Thymeleaf
 * résout automatiquement "index" -> templates/index.html, etc.
 */
@Controller
public class PageController {

    private final ImageSlotService imageSlotService;
    private final PageContentService pageContentService;
    private final HomeContentPresenter homeContentPresenter;
    private final MediaAssetRepository mediaAssetRepository;
    private final PageTextService pageTextService;
    private final PageTextPresenter pageTextPresenter;

    public PageController(ImageSlotService imageSlotService,
                           PageContentService pageContentService,
                           HomeContentPresenter homeContentPresenter,
                           MediaAssetRepository mediaAssetRepository,
                           PageTextService pageTextService,
                           PageTextPresenter pageTextPresenter) {
        this.imageSlotService = imageSlotService;
        this.pageContentService = pageContentService;
        this.homeContentPresenter = homeContentPresenter;
        this.mediaAssetRepository = mediaAssetRepository;
        this.pageTextService = pageTextService;
        this.pageTextPresenter = pageTextPresenter;
    }

    /** Disponible sur toutes les pages rendues par ce contrôleur (y compris le pied de page partagé). */
    @ModelAttribute("legalFooter")
    public LegalFooter legalFooter() {
        return pageContentService.getPublished(PageContentService.ACCUEIL_SLUG).legal();
    }

    @GetMapping("/")
    public String root(Model model) {
        return index(model);
    }

    @GetMapping("/index.html")
    public String index(Model model) {
        model.addAttribute("presentationImage", imageSlotService.resolve(
                ImageSlotSeeder.ACCUEIL_PRESENTATION_SLUG,
                ImageSlotSeeder.ACCUEIL_PRESENTATION_FALLBACK_URL,
                ImageSlotSeeder.ACCUEIL_PRESENTATION_FALLBACK_ALT));
        homeContentPresenter.populateModel(model, pageContentService.getPublished(PageContentService.ACCUEIL_SLUG));

        // Les photos mises en avant (admin) passent devant, dans l'ordre choisi par glisser-déposer ;
        // le reste de la galerie suit dans son ordre habituel.
        List<MediaAsset> galleryPhotos = new java.util.ArrayList<>(mediaAssetRepository.findByInGalleryTrueOrderByCreatedAtAsc().stream()
                .filter(a -> !PartnerAdminController.LOGO_CATEGORY.equals(a.getCategory()))
                .toList());
        galleryPhotos.sort(Comparator
                .comparing((MediaAsset a) -> !a.isFeatured())
                .thenComparing(a -> a.getFeaturedOrder() != null ? a.getFeaturedOrder() : Integer.MAX_VALUE));
        model.addAttribute("galleryPhotos", galleryPhotos);

        return "index";
    }

    @GetMapping("/nos-prestations.html")
    public String nosPrestations(Model model) {
        return textPage(model, PageTextSchemas.PRESTATIONS);
    }

    @GetMapping("/notre-equipe.html")
    public String notreEquipe(Model model, org.springframework.security.web.csrf.CsrfToken csrf) {
        // Formulaire de candidature RH : même raison que pour devis-contact ci-dessous.
        csrf.getToken();
        return textPage(model, PageTextSchemas.EQUIPE);
    }

    @GetMapping("/devis-contact.html")
    public String devisContact(Model model, org.springframework.security.web.csrf.CsrfToken csrf) {
        // Le formulaire de devis contient un jeton CSRF stocké en session : on le génère
        // AVANT le rendu, sinon la session serait créée alors que la page est déjà en
        // cours d'envoi au navigateur (réponse « commitée ») et le serveur couperait la connexion.
        csrf.getToken();
        return textPage(model, PageTextSchemas.CONTACT);
    }

    /** Textes publiés depuis l'Éditeur Front-End (ou textes d'origine tant que rien n'a été publié). */
    private String textPage(Model model, PageTextSchema schema) {
        pageTextPresenter.populateModel(model, schema.slug(), pageTextService.getPublished(schema.slug()));
        return schema.view();
    }

    @GetMapping("/mentions-legales.html")
    public String mentionsLegales(Model model) {
        return textPage(model, PageTextSchemas.INFOS);
    }

    @GetMapping("/authentification")
    public String authentification() {
        return "authentification";
    }

    @GetMapping("/mot-de-passe-oublie")
    public String motDePasseOublie() {
        return "mot-de-passe-oublie";
    }
}
