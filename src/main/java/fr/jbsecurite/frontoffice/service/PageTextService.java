package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.model.PageContent;
import fr.jbsecurite.frontoffice.model.PageTextSchema;
import fr.jbsecurite.frontoffice.model.PageTextSchemas;
import fr.jbsecurite.frontoffice.model.PublicationHistoryEntry;
import fr.jbsecurite.frontoffice.repository.PageContentRepository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Textes des pages Nos Prestations, Notre Équipe et Devis &amp; Contact.
 *
 * Mêmes règles que la page d'accueil (voir {@link PageContentService}) et
 * mêmes tables : brouillon / publié par page, publication avec archivage de
 * la version précédente, restauration dans le brouillon. Le contenu est une
 * simple table clé → texte ; toute clé absente (premier démarrage, champ
 * ajouté dans une mise à jour) reprend le texte d'origine du site.
 */
@Service
public class PageTextService {

    private static final TypeReference<Map<String, String>> TEXTS = new TypeReference<>() {
    };

    private final PageContentRepository repository;
    private final PageContentService pageContentService;
    private final ObjectMapper objectMapper;

    public PageTextService(PageContentRepository repository,
                           PageContentService pageContentService,
                           ObjectMapper objectMapper) {
        this.repository = repository;
        this.pageContentService = pageContentService;
        this.objectMapper = objectMapper;
    }

    public static boolean supports(String slug) {
        return PageTextSchemas.find(slug).isPresent();
    }

    public Map<String, String> getDraft(String slug) {
        return read(slug, PageContent.State.DRAFT);
    }

    public Map<String, String> getPublished(String slug) {
        return read(slug, PageContent.State.PUBLISHED);
    }

    /** N'enregistre que les champs connus de la page ; les autres clés sont ignorées. */
    public Instant saveDraft(String slug, Map<String, String> submitted) {
        PageTextSchema schema = schema(slug);
        Map<String, String> clean = new LinkedHashMap<>();
        for (PageTextSchema.Field field : schema.fields()) {
            String value = submitted != null ? submitted.get(field.key()) : null;
            clean.put(field.key(), value != null ? value : field.defaultValue());
        }

        PageContent draft = repository.findByPageSlugAndState(slug, PageContent.State.DRAFT)
                .orElseGet(() -> {
                    PageContent created = new PageContent();
                    created.setPageSlug(slug);
                    created.setState(PageContent.State.DRAFT);
                    return created;
                });
        Instant now = Instant.now();
        draft.setContentJson(serialize(clean));
        draft.setUpdatedAt(now);
        repository.save(draft);
        return now;
    }

    /** Erreurs bloquant la publication (champ vide ou trop long), en français. */
    public List<String> validate(String slug, Map<String, String> texts) {
        List<String> errors = new ArrayList<>();
        for (PageTextSchema.Field field : schema(slug).fields()) {
            String value = texts.get(field.key());
            String name = field.group() != null ? field.group() + " – " + field.label() : field.label();
            if (value == null || value.isBlank()) {
                errors.add("« " + name + " » ne peut pas être vide.");
            } else if (value.length() > field.maxLength()) {
                errors.add("« " + name + " » dépasse " + field.maxLength() + " caractères.");
            } else if (field.key().endsWith("Url") && !value.strip().matches("(?i)^https?://\\S+$")) {
                errors.add("« " + name + " » doit être une adresse complète commençant par https://");
            }
        }
        return errors;
    }

    /** Publie le brouillon ; sans brouillon (rien modifié), le texte d'origine est publié. */
    public void publish(String slug) {
        if (repository.findByPageSlugAndState(slug, PageContent.State.DRAFT).isEmpty()) {
            saveDraft(slug, getDraft(slug));
        }
        pageContentService.publish(slug);
    }

    public String headline(String slug, PublicationHistoryEntry entry) {
        Map<String, String> texts = merge(schema(slug), entry.getContentJson());
        return texts.get(schema(slug).headlineKey());
    }

    private Map<String, String> read(String slug, PageContent.State state) {
        PageTextSchema schema = schema(slug);
        return repository.findByPageSlugAndState(slug, state)
                .map(row -> merge(schema, row.getContentJson()))
                .orElseGet(schema::defaults);
    }

    private Map<String, String> merge(PageTextSchema schema, String json) {
        Map<String, String> merged = schema.defaults();
        try {
            Map<String, String> stored = objectMapper.readValue(json, TEXTS);
            merged.replaceAll((key, fallback) -> {
                String value = stored.get(key);
                return value != null ? value : fallback;
            });
        } catch (Exception e) {
            // Contenu illisible : la page reste affichée avec ses textes d'origine.
        }
        return merged;
    }

    private String serialize(Map<String, String> texts) {
        try {
            return objectMapper.writeValueAsString(texts);
        } catch (Exception e) {
            throw new IllegalStateException("Impossible de sérialiser les textes de la page.", e);
        }
    }

    private static PageTextSchema schema(String slug) {
        return PageTextSchemas.find(slug)
                .orElseThrow(() -> new IllegalArgumentException("Page inconnue : « " + slug + " »."));
    }
}
