package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.model.Hero;
import fr.jbsecurite.frontoffice.model.HomeContent;
import fr.jbsecurite.frontoffice.model.ImageSlot;
import fr.jbsecurite.frontoffice.model.LegalFooter;
import fr.jbsecurite.frontoffice.model.Metric;
import fr.jbsecurite.frontoffice.model.PageContent;
import fr.jbsecurite.frontoffice.model.PublicationHistoryEntry;
import fr.jbsecurite.frontoffice.model.ServiceOffer;
import fr.jbsecurite.frontoffice.model.Testimonial;
import fr.jbsecurite.frontoffice.repository.PageContentRepository;
import fr.jbsecurite.frontoffice.repository.PublicationHistoryRepository;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.jbsecurite.frontoffice.seeder.ImageSlotSeeder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Lit/écrit le contenu JSON brouillon et publié de la page d'accueil.
 *
 * Règles (imposées par le cahier des charges) :
 * - l'édition écrit toujours la ligne DRAFT ;
 * - publier copie DRAFT vers PUBLISHED et archive l'ancienne PUBLISHED ;
 * - les pages publiques lisent PUBLISHED, jamais DRAFT ;
 * - si aucune ligne n'existe encore (premier démarrage), un contenu par
 *   défaut codé en dur (les vrais textes/photos actuels du site) est
 *   renvoyé : la page publique ne doit jamais planter ni s'afficher vide.
 */
@Service
public class PageContentService {

    public static final String ACCUEIL_SLUG = "accueil";

    private final PageContentRepository repository;
    private final PublicationHistoryRepository historyRepository;
    private final ObjectMapper objectMapper;

    public PageContentService(PageContentRepository repository,
                               PublicationHistoryRepository historyRepository,
                               ObjectMapper objectMapper) {
        this.repository = repository;
        this.historyRepository = historyRepository;
        this.objectMapper = objectMapper;
    }

    public HomeContent getDraft(String slug) {
        return repository.findByPageSlugAndState(slug, PageContent.State.DRAFT)
                .map(this::deserialize)
                .orElseGet(this::defaultHomeContent);
    }

    public HomeContent getPublished(String slug) {
        return repository.findByPageSlugAndState(slug, PageContent.State.PUBLISHED)
                .map(this::deserialize)
                .orElseGet(this::defaultHomeContent);
    }

    public Instant saveDraft(String slug, HomeContent content) {
        PageContent draft = repository.findByPageSlugAndState(slug, PageContent.State.DRAFT)
                .orElseGet(() -> {
                    PageContent created = new PageContent();
                    created.setPageSlug(slug);
                    created.setState(PageContent.State.DRAFT);
                    return created;
                });
        Instant now = Instant.now();
        draft.setContentJson(serialize(content));
        draft.setUpdatedAt(now);
        repository.save(draft);
        return now;
    }

    /**
     * Copie DRAFT vers PUBLISHED. L'ancienne version PUBLISHED (si elle
     * existe) est archivée dans publication_history avant d'être écrasée.
     */
    public void publish(String slug) {
        PageContent draft = repository.findByPageSlugAndState(slug, PageContent.State.DRAFT)
                .orElseThrow(() -> new IllegalStateException("Aucun brouillon à publier pour « " + slug + " »."));

        Optional<PageContent> currentPublished = repository.findByPageSlugAndState(slug, PageContent.State.PUBLISHED);
        currentPublished.ifPresent(published -> {
            PublicationHistoryEntry archived = new PublicationHistoryEntry();
            archived.setPageSlug(slug);
            archived.setContentJson(published.getContentJson());
            archived.setPublishedAt(published.getUpdatedAt());
            historyRepository.save(archived);
        });

        PageContent published = currentPublished.orElseGet(() -> {
            PageContent created = new PageContent();
            created.setPageSlug(slug);
            created.setState(PageContent.State.PUBLISHED);
            return created;
        });
        published.setContentJson(draft.getContentJson());
        published.setUpdatedAt(Instant.now());
        repository.save(published);
    }

    /** Description publiée du pôle illustré par cet emplacement d'image, s'il y en a un. */
    public Optional<String> serviceDescription(String imageSlot) {
        return findService(getPublished(ACCUEIL_SLUG), imageSlot).map(ServiceOffer::description);
    }

    /**
     * Réécrit la description du pôle illustré par cet emplacement d'image,
     * depuis la fenêtre de modification de la médiathèque. C'est une retouche
     * ciblée et immédiate, comme le changement de photo : elle s'applique au
     * contenu publié (l'ancienne version étant archivée, comme lors d'une
     * publication) ET au brouillon, pour qu'une publication ultérieure ne
     * l'efface pas. Les autres modifications en cours du brouillon sont conservées.
     *
     * @return false si aucun pôle n'utilise cet emplacement.
     */
    public boolean updateServiceDescription(String imageSlot, String description) {
        return updateServiceText(imageSlot, null, description);
    }

    /** Titre publié du pôle illustré par cet emplacement d'image, s'il y en a un. */
    public Optional<String> serviceTitle(String imageSlot) {
        return findService(getPublished(ACCUEIL_SLUG), imageSlot).map(ServiceOffer::title);
    }

    /**
     * Comme {@link #updateServiceDescription}, pour le titre et/ou la
     * description du pôle ({@code null} = inchangé).
     */
    public boolean updateServiceText(String imageSlot, String title, String description) {
        if (findService(getPublished(ACCUEIL_SLUG), imageSlot).isEmpty()) {
            return false;
        }

        Optional<PageContent> currentPublished = repository.findByPageSlugAndState(ACCUEIL_SLUG, PageContent.State.PUBLISHED);
        currentPublished.ifPresent(published -> {
            PublicationHistoryEntry archived = new PublicationHistoryEntry();
            archived.setPageSlug(ACCUEIL_SLUG);
            archived.setContentJson(published.getContentJson());
            archived.setPublishedAt(published.getUpdatedAt());
            historyRepository.save(archived);
        });

        Instant now = Instant.now();
        HomeContent published = withServiceText(getPublished(ACCUEIL_SLUG), imageSlot, title, description);
        saveState(PageContent.State.PUBLISHED, published, now);
        // Sans brouillon en cours, le brouillon repart du contenu publié.
        HomeContent draft = repository.findByPageSlugAndState(ACCUEIL_SLUG, PageContent.State.DRAFT)
                .map(row -> withServiceText(deserialize(row), imageSlot, title, description))
                .orElse(published);
        saveState(PageContent.State.DRAFT, draft, now);
        return true;
    }

    private void saveState(PageContent.State state, HomeContent content, Instant when) {
        PageContent row = repository.findByPageSlugAndState(ACCUEIL_SLUG, state)
                .orElseGet(() -> {
                    PageContent created = new PageContent();
                    created.setPageSlug(ACCUEIL_SLUG);
                    created.setState(state);
                    return created;
                });
        row.setContentJson(serialize(content));
        row.setUpdatedAt(when);
        repository.save(row);
    }

    private static Optional<ServiceOffer> findService(HomeContent content, String imageSlot) {
        if (content.services() == null || imageSlot == null) {
            return Optional.empty();
        }
        return content.services().stream()
                .filter(service -> imageSlot.equals(service.imageSlot()))
                .findFirst();
    }

    private static HomeContent withServiceText(HomeContent content, String imageSlot, String title, String description) {
        if (content.services() == null) {
            return content;
        }
        List<ServiceOffer> services = content.services().stream()
                .map(s -> imageSlot.equals(s.imageSlot())
                        ? new ServiceOffer(s.id(), s.icon(), title != null ? title : s.title(),
                                description != null ? description : s.description(), s.visible(), s.position(), s.imageSlot())
                        : s)
                .toList();
        return new HomeContent(content.hero(), content.metrics(), services, content.testimonials(), content.legal());
    }

    public List<PublicationHistoryEntry> history(String slug) {
        return historyRepository.findByPageSlugOrderByPublishedAtDesc(slug);
    }

    /** Recharge le brouillon à partir d'une ancienne version archivée (pas de retour direct en production). */
    public void restoreToDraft(String slug, Long historyId) {
        PublicationHistoryEntry entry = historyRepository.findById(historyId)
                .filter(e -> e.getPageSlug().equals(slug))
                .orElseThrow(() -> new IllegalArgumentException("Version d'historique introuvable."));

        PageContent draft = repository.findByPageSlugAndState(slug, PageContent.State.DRAFT)
                .orElseGet(() -> {
                    PageContent created = new PageContent();
                    created.setPageSlug(slug);
                    created.setState(PageContent.State.DRAFT);
                    return created;
                });
        draft.setContentJson(entry.getContentJson());
        draft.setUpdatedAt(Instant.now());
        repository.save(draft);
    }

    public String toJson(HomeContent content) {
        return serialize(content);
    }

    /**
     * JSON prêt à être inséré tel quel (th:utext) dans un bloc
     * {@code <script type="application/json">} : échappe "<" en < pour
     * qu'un champ texte contenant "&lt;/script&gt;" ne puisse jamais couper
     * le bloc script et injecter du HTML/JS dans le navigateur de l'admin.
     */
    public String toJsonForScriptEmbedding(HomeContent content) {
        return serialize(content).replace("<", "\\u003c");
    }

    public HomeContent readHistoryEntry(PublicationHistoryEntry entry) {
        return deserialize(entry.getContentJson());
    }

    private HomeContent deserialize(PageContent pageContent) {
        return deserialize(pageContent.getContentJson());
    }

    private HomeContent deserialize(String json) {
        try {
            return objectMapper.readValue(json, HomeContent.class);
        } catch (Exception e) {
            throw new IllegalStateException("Contenu JSON de page illisible.", e);
        }
    }

    private String serialize(HomeContent content) {
        try {
            return objectMapper.writeValueAsString(content);
        } catch (Exception e) {
            throw new IllegalStateException("Impossible de sérialiser le contenu de page.", e);
        }
    }

    /** Les vrais textes/photos actuellement en dur dans index.html, repris ici comme filet de sécurité. */
    private HomeContent defaultHomeContent() {
        Hero hero = new Hero(
                "Votre Partenaire de Confiance pour la Sécurité Privée & le Gardiennage",
                "Protection rigoureuse des sites sensibles, sécurisation événementielle de grande envergure et brigades cynophiles certifiées. Rigueur militaire, réactivité sous 2h et respect scrupuleux du Code de la Sécurité Intérieure.",
                "07 86 74 77 59",
                "Demander un devis immédiat", "devis-contact.html",
                "Découvrir nos équipes", "notre-equipe.html",
                "hero-accueil"
        );

        List<Metric> metrics = List.of(
                new Metric("+2 Ans", "D'expérience Terrain"),
                new Metric("100%", "Diplômés & CNAPS"),
                new Metric("24/7", "Disponibilité Permanente"),
                new Metric("+250", "Événements Sécurisés")
        );

        List<ServiceOffer> services = List.of(
                new ServiceOffer("evenementiel", "festival", "Surveillance Événementielle",
                        "Gestion des foules, sécurisation des backstages, encadrement des accès VIP et maintien du calme lors de manifestations publiques et privées.",
                        true, 0, ImageSlotSeeder.PRESTATION_EVENEMENTIEL_SLUG),
                new ServiceOffer("cynophile", "pets", "Équipe Cynophile / Maître-Chien",
                        "Effet dissuasif maximal pour les grandes emprises, entrepôts, parkings et chantiers de construction isolés.",
                        true, 1, ImageSlotSeeder.PRESTATION_CYNOPHILE_SLUG),
                new ServiceOffer("filtrage", "how_to_reg", "Filtrage & Palpation de Sécurité",
                        "Contrôle méthodique des entrées, vérification des badges, inspection visuelle des sacs et palpations réglementées.",
                        true, 2, ImageSlotSeeder.PRESTATION_FILTRAGE_SLUG),
                new ServiceOffer("vip", "badge", "Accueil Sécurisé & Contrôle des Accréditations",
                        "Agents d'accueil-sécurité pour entreprises, salons et réceptions : vérification des invitations, remise des badges et tenue des listes d'accès.",
                        true, 3, ImageSlotSeeder.PRESTATION_VIP_SLUG)
        );

        List<Testimonial> testimonials = List.of(
                new Testimonial("t1", "Antoine L.", "Directeur d'Agence Événementielle (Amiens)",
                        "Nous avons sollicité JB Sécurité pour un gala rassemblant 450 personnes. Agents d'une politesse remarquable, gestion du vestiaire et filtrage sans aucune faille. Je recommande les yeux fermés.",
                        5, true, 0),
                new Testimonial("t2", "Marc R.", "Conducteur de Travaux BTP (Somme)",
                        "Sécurisation de notre chantier logistique avec maître-chien suite à des tentatives de vol de métaux. Zéro intrusion depuis la mise en place du gardiennage de nuit. Prestation impeccable.",
                        5, true, 1),
                new Testimonial("t3", "Sophie D.", "Gérante de Complexe Festif",
                        "Disponibles 24/7 avec un vrai numéro d'urgence opérationnel. Lorsque nous avons eu besoin d'agents supplémentaires au pied levé un samedi soir, l'équipe a été déployée en moins de 90 minutes.",
                        5, true, 2)
        );

        LegalFooter legal = new LegalFooter(
                "AUT-080-2123-10-29-20240955140",
                "",
                "L'autorisation d'exercice ne confère aucune prérogative de puissance publique à l'entreprise ou aux personnes qui en bénéficient (Art. L612-14 CSI)."
        );

        return new HomeContent(hero, metrics, services, testimonials, legal);
    }
}
