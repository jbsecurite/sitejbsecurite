package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.model.MediaAsset;
import fr.jbsecurite.frontoffice.repository.MediaAssetRepository;
import fr.jbsecurite.frontoffice.model.PageContent;
import fr.jbsecurite.frontoffice.repository.PageContentRepository;
import fr.jbsecurite.frontoffice.model.PageTextSchemas;
import fr.jbsecurite.frontoffice.repository.PublicationHistoryRepository;
import fr.jbsecurite.frontoffice.controller.admin.PartnerAdminController;
import fr.jbsecurite.frontoffice.model.QuoteRequest;
import fr.jbsecurite.frontoffice.repository.QuoteRequestRepository;
import fr.jbsecurite.frontoffice.repository.LucieConversationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Chiffres et listes du tableau de bord, calculés à partir des vraies données
 * du site : devis reçus, conversations Lucie, pages publiées, médiathèque.
 */
@Service
public class DashboardService {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final int ACTIVITY_SIZE = 6;

    private final QuoteRequestRepository quotes;
    private final LucieConversationRepository lucie;
    private final MediaAssetRepository media;
    private final PageContentRepository pages;
    private final PublicationHistoryRepository history;
    private final ImageSlotService imageSlotService;
    private final PageContentService pageContentService;
    private final PageTextService pageTextService;

    public DashboardService(QuoteRequestRepository quotes,
                            LucieConversationRepository lucie,
                            MediaAssetRepository media,
                            PageContentRepository pages,
                            PublicationHistoryRepository history,
                            ImageSlotService imageSlotService,
                            PageContentService pageContentService,
                            PageTextService pageTextService) {
        this.pageTextService = pageTextService;
        this.quotes = quotes;
        this.lucie = lucie;
        this.media = media;
        this.pages = pages;
        this.history = history;
        this.imageSlotService = imageSlotService;
        this.pageContentService = pageContentService;
    }

    public record QuoteStats(long total, long unread, long urgentUnread, long ordinaryUnread, long today) {
    }

    public record MediaStats(long total, long photos, long videos, long inGallery, String storageLabel) {
    }

    public record PageCard(int number, String label, String publicPath, String editUrl, String thumbnailUrl,
                           String icon, String summary, String updatedLabel, boolean pendingDraft) {
    }

    /** Une ligne du flux d'activité. {@code kind} : quote, quote-urgent, publication, media, lucie. */
    public record Activity(String kind, String icon, String title, String text, String meta, String link,
                           String linkLabel, Instant at, String agoLabel) {
    }

    @Transactional(readOnly = true)
    public QuoteStats quoteStats() {
        List<QuoteRequest> all = quotes.findAll();
        long unread = all.stream().filter(QuoteRequest::isUnread).count();
        long urgentUnread = all.stream().filter(q -> q.isUnread() && q.isUrgent()).count();
        Instant startOfDay = LocalDate.now(PARIS).atStartOfDay(PARIS).toInstant();
        long today = all.stream().filter(q -> q.getCreatedAt() != null && !q.getCreatedAt().isBefore(startOfDay)).count();
        return new QuoteStats(all.size(), unread, urgentUnread, unread - urgentUnread, today);
    }

    public long lucieTotal() {
        return lucie.count();
    }

    @Transactional(readOnly = true)
    public MediaStats mediaStats() {
        List<MediaAsset> assets = media.findAll().stream()
                .filter(a -> !PartnerAdminController.LOGO_CATEGORY.equals(a.getCategory()))
                .toList();
        long videos = assets.stream().filter(MediaAsset::isVideo).count();
        long inGallery = assets.stream().filter(MediaAsset::isInGallery).count();
        // Seuls les fichiers téléversés occupent l'espace de stockage (les photos d'origine font partie du site).
        long bytes = assets.stream().filter(a -> !a.isLegacyAsset()).mapToLong(MediaAsset::getSizeBytes).sum();
        return new MediaStats(assets.size(), assets.size() - videos, videos, inGallery, sizeLabel(bytes));
    }

    @Transactional(readOnly = true)
    public List<PageCard> pageCards() {
        String heroUrl = imageSlotService.resolve(
                pageContentService.getPublished(PageContentService.ACCUEIL_SLUG).hero().heroImageSlot(),
                HomeContentPresenter.HERO_IMAGE_SLOT_FALLBACK_URL, HomeContentPresenter.HERO_IMAGE_SLOT_FALLBACK_ALT).url();
        return List.of(
                pageCard(1, PageContentService.ACCUEIL_SLUG, "Accueil", "/", "/admin/pages",
                        heroUrl, null, "Bannière, chiffres clés, prestations, avis clients."),
                pageCard(2, PageTextSchemas.PRESTATIONS_SLUG, PageTextSchemas.PRESTATIONS.label(),
                        PageTextSchemas.PRESTATIONS.publicPath(), "/admin/pages?onglet=" + PageTextSchemas.PRESTATIONS_SLUG,
                        "/assets/images/maitre-chien.webp", null, "Gardiennage, événementiel, maître-chien."),
                pageCard(3, PageTextSchemas.EQUIPE_SLUG, PageTextSchemas.EQUIPE.label(),
                        PageTextSchemas.EQUIPE.publicPath(), "/admin/pages?onglet=" + PageTextSchemas.EQUIPE_SLUG,
                        "/assets/images/equipe-banniere.webp", null, "Organigramme, visages du terrain, déontologie."),
                pageCard(4, PageTextSchemas.CONTACT_SLUG, PageTextSchemas.CONTACT.label(),
                        PageTextSchemas.CONTACT.publicPath(), "/admin/pages?onglet=" + PageTextSchemas.CONTACT_SLUG,
                        null, "contact_phone", "Formulaire de devis, coordonnées, astreinte.")
        );
    }

    private PageCard pageCard(int number, String slug, String label, String publicPath, String editUrl,
                              String thumbnailUrl, String icon, String summary) {
        Optional<PageContent> published = pages.findByPageSlugAndState(slug, PageContent.State.PUBLISHED);
        Optional<PageContent> draft = pages.findByPageSlugAndState(slug, PageContent.State.DRAFT);
        Instant publishedAt = published.map(PageContent::getUpdatedAt).orElse(null);
        // Brouillon plus récent que la version en ligne : des modifications attendent d'être publiées.
        boolean pendingDraft = draft.map(PageContent::getUpdatedAt)
                .filter(d -> publishedAt == null || d.isAfter(publishedAt.plusSeconds(1)))
                .isPresent();
        String updated = publishedAt == null ? "Texte d'origine du site" : "Publiée " + ago(publishedAt);
        return new PageCard(number, label, publicPath, editUrl, thumbnailUrl, icon, summary, updated, pendingDraft);
    }

    public long pendingDrafts(List<PageCard> cards) {
        return cards.stream().filter(PageCard::pendingDraft).count();
    }

    /** Date de la dernière mise en ligne, toutes pages confondues (vide si rien n'a encore été publié). */
    @Transactional(readOnly = true)
    public String lastPublicationLabel() {
        return pages.findAll().stream()
                .filter(p -> p.getState() == PageContent.State.PUBLISHED && p.getUpdatedAt() != null)
                .map(PageContent::getUpdatedAt)
                .max(Comparator.naturalOrder())
                .map(at -> DateTimeFormatter.ofPattern("dd/MM/yyyy à HH:mm").withZone(PARIS).format(at))
                .orElse("Aucune pour l'instant");
    }

    /** Date du dernier devis reçu (vide si aucun). */
    public String lastQuoteLabel() {
        return quotes.findTop5ByOrderByCreatedAtDesc().stream().findFirst()
                .map(q -> ago(q.getCreatedAt()))
                .orElse("Aucun pour l'instant");
    }

    /** Numéros affichés sur la page Devis &amp; Contact publiée. */
    public Map<String, String> contactPhones() {
        Map<String, String> texts = pageTextService.getPublished(PageTextSchemas.CONTACT_SLUG);
        return Map.of(
                "urgent", texts.getOrDefault("urgentPhone", ""),
                "standard", texts.getOrDefault("standardPhone", ""),
                "whatsapp", texts.getOrDefault("whatsappPhone", ""));
    }

    /** Derniers événements du site, du plus récent au plus ancien. */
    @Transactional(readOnly = true)
    public List<Activity> activity() {
        List<Activity> events = new ArrayList<>();
        Instant now = Instant.now();

        for (QuoteRequest q : quotes.findTop5ByOrderByCreatedAtDesc()) {
            String who = q.getSociete() != null && !q.getSociete().isBlank() ? q.getNom() + " (" + q.getSociete() + ")" : q.getNom();
            String where = q.getZone() != null && !q.getZone().isBlank() ? " – " + q.getZone() : "";
            String effectif = q.getEffectif() != null && !q.getEffectif().isBlank() ? " · " + q.getEffectif() : "";
            boolean urgent = q.isUrgent() && q.isUnread();
            events.add(new Activity(urgent ? "quote-urgent" : "quote",
                    urgent ? "emergency" : "request_quote",
                    urgent ? "Nouvelle demande de devis urgente" : "Demande de devis",
                    who + " – " + q.getMission() + where + effectif,
                    "Réf. DEV-" + q.getId() + (q.isUnread() ? " · non lu" : ""),
                    "/admin/devis/" + q.getId(), "Ouvrir le devis", q.getCreatedAt(), ago(q.getCreatedAt(), now)));
        }

        history.findAll().stream()
                .sorted(Comparator.comparing(fr.jbsecurite.frontoffice.model.PublicationHistoryEntry::getPublishedAt).reversed())
                .limit(5)
                .forEach(entry -> events.add(new Activity("publication", "edit_note",
                        "Page « " + pageLabel(entry.getPageSlug()) + " » republiée",
                        "Une nouvelle version a été mise en ligne. L'ancienne est conservée dans l'historique.",
                        "Page impactée : " + pagePath(entry.getPageSlug()),
                        "/admin/pages/" + entry.getPageSlug() + "/historique", "Voir l'historique",
                        entry.getPublishedAt(), ago(entry.getPublishedAt(), now))));

        media.findAll().stream()
                .filter(a -> !a.isLegacyAsset() && a.getCreatedAt() != null)
                .filter(a -> !PartnerAdminController.LOGO_CATEGORY.equals(a.getCategory()))
                .sorted(Comparator.comparing(MediaAsset::getCreatedAt).reversed())
                .limit(5)
                .forEach(a -> events.add(new Activity("media", a.isVideo() ? "video_library" : "add_photo_alternate",
                        a.isVideo() ? "Nouvelle vidéo téléversée" : "Nouvelle photo téléversée",
                        a.getAltText(),
                        a.getOriginalFileName() + " · " + sizeLabel(a.getSizeBytes()),
                        "/admin/medias", "Médiathèque", a.getCreatedAt(), ago(a.getCreatedAt(), now))));

        lucie.findTop5ByOrderByUpdatedAtDesc().forEach(c -> events.add(new Activity("lucie", "support_agent",
                "Question posée à Lucie", c.getFirstQuestion(),
                c.getQuestionCount() + " question(s)" + (c.isUnread() ? " · non lu" : ""),
                "/admin/lucie/" + c.getId(), "Lire la conversation", c.getUpdatedAt(), ago(c.getUpdatedAt(), now))));

        return events.stream()
                .filter(e -> e.at() != null)
                .sorted(Comparator.comparing(Activity::at).reversed())
                .limit(ACTIVITY_SIZE)
                .toList();
    }

    private static String pageLabel(String slug) {
        if (PageContentService.ACCUEIL_SLUG.equals(slug)) {
            return "Accueil";
        }
        return PageTextSchemas.find(slug).map(s -> s.label()).orElse(slug);
    }

    private static String pagePath(String slug) {
        if (PageContentService.ACCUEIL_SLUG.equals(slug)) {
            return "/";
        }
        return PageTextSchemas.find(slug).map(s -> s.publicPath()).orElse("/");
    }

    static String sizeLabel(long bytes) {
        if (bytes < 1024 * 1024) {
            return Math.max(1, Math.round(bytes / 1024.0)) + " Ko";
        }
        return String.format(Locale.FRANCE, "%.1f Mo", bytes / (1024.0 * 1024.0));
    }

    private static String ago(Instant at) {
        return ago(at, Instant.now());
    }

    /** « il y a 8 min », « il y a 2 h 15 », « hier à 18:30 », « le 12/10/2024 ». */
    static String ago(Instant at, Instant now) {
        if (at == null) {
            return "";
        }
        Duration d = Duration.between(at, now);
        if (d.isNegative() || d.toMinutes() < 1) {
            return "à l'instant";
        }
        if (d.toMinutes() < 60) {
            return "il y a " + d.toMinutes() + " min";
        }
        if (d.toHours() < 24) {
            long min = d.toMinutesPart();
            return "il y a " + d.toHours() + " h" + (min > 0 ? String.format(" %02d", min) : "");
        }
        LocalDate day = at.atZone(PARIS).toLocalDate();
        LocalDate today = now.atZone(PARIS).toLocalDate();
        String time = DateTimeFormatter.ofPattern("HH:mm").withZone(PARIS).format(at);
        if (day.equals(today.minusDays(1))) {
            return "hier à " + time;
        }
        if (d.toDays() < 7) {
            return "il y a " + Math.max(2, d.toDays()) + " jours";
        }
        return "le " + DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(PARIS).format(at);
    }
}
