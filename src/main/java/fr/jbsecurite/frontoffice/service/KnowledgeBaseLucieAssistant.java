package fr.jbsecurite.frontoffice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.jbsecurite.frontoffice.model.ChatMessage;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Lucie sans IA : base de connaissances locale ({@code lucie/lucie-kb.json},
 * 216 questions-réponses tirées du site), aucun appel externe, aucun coût.
 *
 * <p>Chaque entrée porte des mots-clés ({@code kw}). La question du visiteur
 * est normalisée (minuscules, sans accents, mots vides retirés, mots tronqués
 * à 6 lettres) puis comparée à ces mots-clés. Au-dessus d'un seuil, la réponse
 * est servie avec ses suggestions ({@code next}) ; en dessous, Lucie oriente
 * vers le téléphone et le devis. Pour qu'une question non reconnue le soit,
 * il suffit d'enrichir le champ {@code kw} de l'entrée concernée.</p>
 */
public class KnowledgeBaseLucieAssistant implements LucieAssistant {

    static final String KB_RESOURCE = "/lucie/lucie-kb.json";

    /** Score minimal pour accepter une réponse. */
    static final double THRESHOLD = 1.6;
    /** Si la 2e réponse est presque aussi pertinente, elle est proposée en suggestion. */
    static final double ALTERNATIVE_RATIO = 0.85;

    private static final String UNKNOWN = "Je n'ai pas la réponse à cette question. Un conseiller vous "
            + "répondra directement : standard 09 80 26 55 90, e-mail contact@jbsecurite.fr, "
            + "ou formulaire sur devis-contact.html.";
    private static final List<String> UNKNOWN_NEXT = List.of("contact.tel", "devis.demander", "meta.aide");

    private static final Set<String> STOP_WORDS = Set.copyOf(Arrays.asList((
            "le la les un une des du de d a au aux et ou que qui quoi quel quelle quels quelles est "
            + "sont etre avoir je tu il elle on nous vous ils elles me te se mon ma mes ton ta tes son sa ses "
            + "notre nos votre vos leur leurs ce cet cette ces pour par avec sans dans sur sous chez en y "
            + "pas ne plus moins tres bien tout tous toute toutes meme aussi comme si alors donc car mais "
            + "ai as ont avez avons etes sommes fait faire faites puis peut peux pouvez dois doit "
            + "bonjour svp merci s il plait").split(" ")));

    record Entry(String id, String question, String answer, List<String> next, Map<String, Double> weights) {
    }

    private final List<Entry> entries;
    private final Map<String, Entry> byId = new HashMap<>();
    private final Map<String, Entry> byQuestion = new HashMap<>();

    public KnowledgeBaseLucieAssistant(ObjectMapper mapper) {
        this.entries = load(mapper);
        for (Entry entry : entries) {
            byId.put(entry.id(), entry);
            byQuestion.putIfAbsent(normalize(entry.question()).strip(), entry);
        }
    }

    private static List<Entry> load(ObjectMapper mapper) {
        try (InputStream in = KnowledgeBaseLucieAssistant.class.getResourceAsStream(KB_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Base de connaissances de Lucie introuvable : " + KB_RESOURCE);
            }
            List<Entry> list = new ArrayList<>();
            for (JsonNode node : mapper.readTree(in).path("entries")) {
                Map<String, Double> weights = new HashMap<>();
                // Mots de la question : poids 0,6 ; mots-clés : poids 1 (prioritaires).
                for (String word : stems(node.path("q").asText(""))) {
                    weights.merge(word, 0.6, Math::max);
                }
                for (String word : stems(node.path("kw").asText(""))) {
                    weights.merge(word, 1.0, Math::max);
                }
                List<String> next = new ArrayList<>();
                node.path("next").forEach(n -> next.add(n.asText()));
                list.add(new Entry(node.path("id").asText(), node.path("q").asText(),
                        node.path("a").asText(), List.copyOf(next), Map.copyOf(weights)));
            }
            return List.copyOf(list);
        } catch (IOException e) {
            throw new UncheckedIOException("Base de connaissances de Lucie illisible", e);
        }
    }

    int size() {
        return entries.size();
    }

    @Override
    public String reply(List<ChatMessage> conversation) {
        return answer(conversation).text();
    }

    @Override
    public LucieReply answer(List<ChatMessage> conversation) {
        String question = conversation.isEmpty() ? "" : conversation.get(conversation.size() - 1).content();

        // Clic sur une suggestion : la question est reprise mot pour mot.
        Entry exact = byQuestion.get(normalize(question).strip());
        if (exact != null) {
            return reply(exact, null);
        }

        List<String> words = new ArrayList<>(new LinkedHashSet<>(stems(question)));
        if (words.isEmpty()) {
            return unknown();
        }
        Entry best = null;
        Entry second = null;
        double bestScore = 0;
        double secondScore = 0;
        for (Entry entry : entries) {
            double score = 0;
            int hits = 0;
            for (String word : words) {
                Double weight = entry.weights().get(word);
                if (weight != null) {
                    score += weight;
                    hits++;
                }
            }
            if (hits > 0) {
                // Bonus de couverture : une question courte entièrement reconnue l'emporte.
                score *= 1 + ((double) hits / words.size()) * 0.6;
            }
            if (score > bestScore) {
                second = best;
                secondScore = bestScore;
                best = entry;
                bestScore = score;
            } else if (score > secondScore) {
                second = entry;
                secondScore = score;
            }
        }
        if (best == null || bestScore < THRESHOLD) {
            return unknown();
        }
        Entry alternative = second != null && secondScore >= bestScore * ALTERNATIVE_RATIO ? second : null;
        return reply(best, alternative);
    }

    private LucieReply reply(Entry entry, Entry alternative) {
        Map<String, String> suggestions = new LinkedHashMap<>();
        if (alternative != null) {
            suggestions.put(alternative.id(), alternative.question());
        }
        for (String id : entry.next()) {
            Entry next = byId.get(id);
            if (next != null) {
                suggestions.putIfAbsent(id, next.question());
            }
        }
        return new LucieReply(entry.answer(), List.copyOf(suggestions.values()));
    }

    private LucieReply unknown() {
        List<String> suggestions = UNKNOWN_NEXT.stream()
                .map(byId::get).filter(e -> e != null).map(Entry::question).toList();
        return new LucieReply(UNKNOWN, suggestions);
    }

    /** Mots significatifs, tronqués à 6 lettres. */
    static List<String> stems(String text) {
        return Arrays.stream(normalize(text).split(" "))
                .filter(w -> w.length() > 1 && !STOP_WORDS.contains(w))
                .map(w -> w.length() > 6 ? w.substring(0, 6) : w)
                .toList();
    }

    /** Minuscules, sans accents, ponctuation remplacée par des espaces. */
    static String normalize(String text) {
        String lower = text == null ? "" : text.toLowerCase(Locale.FRENCH);
        return Normalizer.normalize(lower, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replaceAll("[^a-z0-9]+", " ")
                .strip();
    }
}
