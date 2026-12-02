package fr.jbsecurite.frontoffice;

import fr.jbsecurite.frontoffice.model.ImageSlot;
import fr.jbsecurite.frontoffice.repository.ImageSlotRepository;
import fr.jbsecurite.frontoffice.seeder.ImageSlotSeeder;
import fr.jbsecurite.frontoffice.model.MediaAsset;
import fr.jbsecurite.frontoffice.repository.MediaAssetRepository;
import fr.jbsecurite.frontoffice.service.PageContentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Le cadrage rectangulaire proposé avant l'ajout d'une photo : présence du
 * cadre sur les trois écrans concernés, puis report du cadrage choisi sur la
 * galerie publique de la page d'accueil.
 */
@SpringBootTest
@AutoConfigureMockMvc
class MediaCroppingTest {

    private static final String TEST_ALT = "Photo de test automatisé du cadrage";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MediaAssetRepository mediaRepository;

    @Autowired
    private ImageSlotRepository slotRepository;

    @Autowired
    private PageContentService pageContentService;

    @Test
    @WithMockUser
    void theThreeScreensOfferARectangularFrameBeforeAdding() throws Exception {
        for (String url : List.of("/admin/medias", "/admin/medias/galerie-operationnelle", "/admin/medias/expertises")) {
            mockMvc.perform(get(url))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("data-rcrop")))
                    .andExpect(content().string(containsString("Cadrage de la photo")))
                    .andExpect(content().string(containsString("name=\"cropFocusX\"")))
                    .andExpect(content().string(containsString("name=\"cropZoom\"")));
        }
    }

    @Test
    @WithMockUser
    void operationalAndExpertisesCardsUseTheGalleryCardFormat() throws Exception {
        for (String url : List.of("/admin/medias/galerie-operationnelle", "/admin/medias/expertises")) {
            mockMvc.perform(get(url))
                    .andExpect(status().isOk())
                    // Grille de grandes cartes qui occupent toute la largeur, la
                    // vignette prenant le format réel de l'emplacement sur le site.
                    .andExpect(content().string(containsString("repeat(auto-fit, minmax(min(100%, 280px), 1fr))")))
                    .andExpect(content().string(containsString("aspect-ratio:")))
                    .andExpect(content().string(containsString("w-full h-full object-cover")))
                    // Un clic sur la carte ouvre une fenêtre de modification au lieu
                    // d'allonger la carte avec des volets dépliants.
                    .andExpect(content().string(containsString("data-slot-open=\"slot-modal-")))
                    .andExpect(content().string(containsString("<dialog class=\"slot-modal\"")))
                    .andExpect(content().string(containsString("data-slot-tab=\"cadrage\"")))
                    .andExpect(content().string(not(containsString("<details class=\"mt-space-xs\">"))));
        }
    }

    @Test
    @WithMockUser
    void chosenFramingIsAppliedToTheGalleryTileOnThePublicHomePage() throws Exception {
        mockMvc.perform(multipart("/admin/medias/televerser")
                        .file(new MockMultipartFile("file", "cadrage.png", "image/png", pngBytes()))
                        .param("altText", TEST_ALT)
                        .param("category", "Test")
                        .param("gallery", "true")
                        .param("cropFocusX", "20")
                        .param("cropFocusY", "80")
                        .param("cropZoom", "1.5")
                        .with(csrf()))
                .andExpect(redirectedUrl("/admin/medias"));

        List<MediaAsset> added = mediaRepository.findAll().stream()
                .filter(a -> TEST_ALT.equals(a.getAltText()))
                .toList();
        assertThat(added).hasSize(1);
        MediaAsset asset = added.get(0);
        assertThat(asset.getCropFocusX()).isEqualTo(20.0);
        assertThat(asset.getCropFocusY()).isEqualTo(80.0);
        assertThat(asset.getCropZoom()).isEqualTo(1.5);

        try {
            mockMvc.perform(get("/index.html"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("--crop-x:20.0%;--crop-y:80.0%;--crop-zoom:1.50")));

            // Recadrage ultérieur, sans retéléverser le fichier.
            mockMvc.perform(post("/admin/medias/{id}/cadrage", asset.getId())
                            .param("cropFocusX", "70")
                            .param("cropFocusY", "30")
                            .param("cropZoom", "2")
                            .with(csrf()))
                    .andExpect(redirectedUrl("/admin/medias"));

            mockMvc.perform(get("/index.html"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("--crop-x:70.0%;--crop-y:30.0%;--crop-zoom:2.00")));
        } finally {
            mockMvc.perform(post("/admin/medias/{id}/supprimer", asset.getId()).with(csrf()))
                    .andExpect(redirectedUrl("/admin/medias"));
        }

        assertThat(mediaRepository.findById(asset.getId())).isEmpty();
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(TEST_ALT))));
    }

    /**
     * Le cadrage appartient à l'emplacement : une photo d'origine du site, jamais
     * remplacée, reste ajustable, et la carte d'admin montre le format réellement
     * publié (portrait pour la Galerie Opérationnelle).
     */
    @Test
    @WithMockUser
    void anOriginalPhotoCanBeReframedInItsSlot() throws Exception {
        ImageSlot slot = slotRepository.findBySlug(ImageSlotSeeder.GALERIE_OP_4_SLUG).orElseThrow();

        mockMvc.perform(get("/admin/medias/galerie-operationnelle"))
                .andExpect(status().isOk())
                // La vignette de l'admin a le format exact de la vignette du site.
                .andExpect(content().string(containsString("aspect-ratio:9 / 10")))
                .andExpect(content().string(containsString("/admin/medias/slot/" + slot.getId() + "/cadrage")));

        try {
            mockMvc.perform(post("/admin/medias/slot/{id}/cadrage", slot.getId())
                            .param("section", "galerie-operationnelle")
                            .param("cropFocusX", "35")
                            .param("cropFocusY", "10")
                            .param("cropZoom", "1.2")
                            .with(csrf()))
                    .andExpect(redirectedUrl("/admin/medias/galerie-operationnelle"));

            mockMvc.perform(get("/index.html"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("--crop-x:35.0%;--crop-y:10.0%;--crop-zoom:1.20")));
        } finally {
            mockMvc.perform(post("/admin/medias/slot/{id}/cadrage", slot.getId())
                            .param("section", "galerie-operationnelle")
                            .with(csrf()))
                    .andExpect(redirectedUrl("/admin/medias/galerie-operationnelle"));
        }
    }

    /** Le texte de l'article, pré-rempli dans la fenêtre, se modifie et s'affiche sous la photo. */
    @Test
    @WithMockUser
    void theArticleTextIsPrefilledAndEditable() throws Exception {
        ImageSlot slot = slotRepository.findBySlug(ImageSlotSeeder.GALERIE_OP_2_SLUG).orElseThrow();

        mockMvc.perform(get("/admin/medias/galerie-operationnelle"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"description\"")))
                // Pré-rempli avec le texte d'origine (apostrophe échappée en HTML).
                .andExpect(content().string(containsString(
                        ImageSlotSeeder.GALERIE_OP_2_FALLBACK_TEXT.replace("'", "&#39;"))));

        try {
            mockMvc.perform(post("/admin/medias/slot/{id}/cadrage", slot.getId())
                            .param("section", "galerie-operationnelle")
                            .param("description", "Texte de test automatisé de l'article")
                            .with(csrf()))
                    .andExpect(redirectedUrl("/admin/medias/galerie-operationnelle"));

            mockMvc.perform(get("/index.html"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Texte de test automatisé de l&#39;article")));
        } finally {
            // Renvoyer le texte d'origine remet l'emplacement dans son état d'origine.
            mockMvc.perform(post("/admin/medias/slot/{id}/cadrage", slot.getId())
                            .param("section", "galerie-operationnelle")
                            .param("description", ImageSlotSeeder.GALERIE_OP_2_FALLBACK_TEXT)
                            .with(csrf()))
                    .andExpect(redirectedUrl("/admin/medias/galerie-operationnelle"));
        }
        assertThat(slotRepository.findById(slot.getId()).orElseThrow().getDescription()).isNull();

        // Un texte vide est refusé, sans rien enregistrer.
        mockMvc.perform(post("/admin/medias/slot/{id}/cadrage", slot.getId())
                        .param("section", "galerie-operationnelle")
                        .param("description", "   ")
                        .with(csrf()))
                .andExpect(redirectedUrl("/admin/medias/galerie-operationnelle"));
        assertThat(slotRepository.findById(slot.getId()).orElseThrow().getDescription()).isNull();
    }

    /** Pour un pôle d'Expertises, le texte est la description du pôle, publiée aussitôt. */
    @Test
    @WithMockUser
    void anExpertiseDescriptionCanBeEditedFromItsCard() throws Exception {
        ImageSlot slot = slotRepository.findBySlug(ImageSlotSeeder.PRESTATION_VIP_SLUG).orElseThrow();
        String original = pageContentService.serviceDescription(ImageSlotSeeder.PRESTATION_VIP_SLUG).orElseThrow();

        mockMvc.perform(get("/admin/medias/expertises"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"description\"")));

        try {
            mockMvc.perform(post("/admin/medias/slot/{id}/cadrage", slot.getId())
                            .param("section", "expertises")
                            .param("description", "Description de pôle modifiée par le test")
                            .with(csrf()))
                    .andExpect(redirectedUrl("/admin/medias/expertises"));

            mockMvc.perform(get("/index.html"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Description de pôle modifiée par le test")));
            // Le brouillon suit, pour qu'une prochaine publication ne l'efface pas.
            assertThat(pageContentService.getDraft(PageContentService.ACCUEIL_SLUG).services().stream()
                    .anyMatch(s -> "Description de pôle modifiée par le test".equals(s.description()))).isTrue();
        } finally {
            mockMvc.perform(post("/admin/medias/slot/{id}/cadrage", slot.getId())
                            .param("section", "expertises")
                            .param("description", original)
                            .with(csrf()))
                    .andExpect(redirectedUrl("/admin/medias/expertises"));
        }
    }

    /** Le titre de l'article a son propre champ, séparé du texte, pour les deux sections. */
    @Test
    @WithMockUser
    void theArticleTitleHasItsOwnField() throws Exception {
        // Galerie Opérationnelle : titre porté par l'emplacement.
        ImageSlot op = slotRepository.findBySlug(ImageSlotSeeder.GALERIE_OP_3_SLUG).orElseThrow();
        mockMvc.perform(get("/admin/medias/galerie-operationnelle"))
                .andExpect(content().string(containsString("name=\"title\"")))
                .andExpect(content().string(containsString(ImageSlotSeeder.GALERIE_OP_3_FALLBACK_TITLE)));
        try {
            mockMvc.perform(post("/admin/medias/slot/{id}/cadrage", op.getId())
                            .param("section", "galerie-operationnelle")
                            .param("title", "Titre de test de la galerie")
                            .with(csrf()))
                    .andExpect(redirectedUrl("/admin/medias/galerie-operationnelle"));
            mockMvc.perform(get("/index.html"))
                    .andExpect(content().string(containsString("Titre de test de la galerie")));
        } finally {
            mockMvc.perform(post("/admin/medias/slot/{id}/cadrage", op.getId())
                            .param("section", "galerie-operationnelle")
                            .param("title", ImageSlotSeeder.GALERIE_OP_3_FALLBACK_TITLE)
                            .with(csrf()))
                    .andExpect(redirectedUrl("/admin/medias/galerie-operationnelle"));
        }
        assertThat(slotRepository.findById(op.getId()).orElseThrow().getTitle()).isNull();

        // Expertises : titre du pôle, publié aussitôt, description inchangée.
        ImageSlot vip = slotRepository.findBySlug(ImageSlotSeeder.PRESTATION_VIP_SLUG).orElseThrow();
        String originalTitle = pageContentService.serviceTitle(ImageSlotSeeder.PRESTATION_VIP_SLUG).orElseThrow();
        String originalText = pageContentService.serviceDescription(ImageSlotSeeder.PRESTATION_VIP_SLUG).orElseThrow();
        try {
            mockMvc.perform(post("/admin/medias/slot/{id}/cadrage", vip.getId())
                            .param("section", "expertises")
                            .param("title", "Pôle de test")
                            .param("description", originalText)
                            .with(csrf()))
                    .andExpect(redirectedUrl("/admin/medias/expertises"));
            mockMvc.perform(get("/index.html"))
                    .andExpect(content().string(containsString("Pôle de test")));
            assertThat(pageContentService.serviceDescription(ImageSlotSeeder.PRESTATION_VIP_SLUG)).contains(originalText);
        } finally {
            mockMvc.perform(post("/admin/medias/slot/{id}/cadrage", vip.getId())
                            .param("section", "expertises")
                            .param("title", originalTitle)
                            .with(csrf()))
                    .andExpect(redirectedUrl("/admin/medias/expertises"));
        }
        assertThat(pageContentService.serviceTitle(ImageSlotSeeder.PRESTATION_VIP_SLUG)).contains(originalTitle);
    }

    /** Un vrai PNG minimal : la médiathèque refuse tout ce qui n'a pas une signature d'image valide. */
    private static byte[] pngBytes() throws Exception {
        var out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB), "png", out);
        return out.toByteArray();
    }
}
