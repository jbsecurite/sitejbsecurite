package fr.jbsecurite.frontoffice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Avis Google Business de l'entreprise, récupérés via l'API Google Places
 * (nouvelle version). Google renvoie au plus 5 avis, choisis par lui.
 *
 * <p>Les avis sont gardés en mémoire quelques heures pour limiter les appels
 * (facturés) ; si Google ne répond pas, la dernière liste connue reste
 * affichée. Sans clé ou sans identifiant de lieu, le service ne renvoie rien
 * et l'accueil affiche les témoignages saisis dans l'admin.</p>
 */
@Service
public class GoogleReviewsService {

    private static final Logger log = LoggerFactory.getLogger(GoogleReviewsService.class);
    private static final String FIELD_MASK = "rating,userRatingCount,googleMapsUri,reviews";

    public record GoogleReview(String author, String authorUri, String photoUri,
                               int rating, String text, String relativeTime) {
        public String initial() {
            return author == null || author.isBlank() ? "?" : author.substring(0, 1).toUpperCase();
        }
    }

    public record GoogleReviews(double rating, int total, String mapsUri, List<GoogleReview> reviews) {
        public static final GoogleReviews EMPTY = new GoogleReviews(0, 0, null, List.of());

        public boolean isEmpty() {
            return reviews.isEmpty();
        }
    }

    private final String apiKey;
    private final String placeId;
    private final Duration cacheTtl;
    private final ObjectMapper mapper;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private volatile GoogleReviews cached = GoogleReviews.EMPTY;
    private volatile Instant nextRefresh = Instant.EPOCH;

    public GoogleReviewsService(@Value("${app.google-reviews.api-key:}") String apiKey,
                                @Value("${app.google-reviews.place-id:}") String placeId,
                                @Value("${app.google-reviews.cache-hours:6}") long cacheHours,
                                ObjectMapper mapper) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.placeId = placeId == null ? "" : placeId.trim();
        this.cacheTtl = Duration.ofHours(Math.max(1, cacheHours));
        this.mapper = mapper;
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty() && !placeId.isEmpty();
    }

    /** Avis à afficher (liste vide si non configuré ou jamais récupéré). */
    public GoogleReviews reviews() {
        if (!isConfigured()) {
            return GoogleReviews.EMPTY;
        }
        if (Instant.now().isAfter(nextRefresh)) {
            synchronized (this) {
                if (Instant.now().isAfter(nextRefresh)) {
                    refresh();
                }
            }
        }
        return cached;
    }

    private void refresh() {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://places.googleapis.com/v1/places/"
                            + URLEncoder.encode(placeId, StandardCharsets.UTF_8) + "?languageCode=fr"))
                    .timeout(Duration.ofSeconds(8))
                    .header("X-Goog-Api-Key", apiKey)
                    .header("X-Goog-FieldMask", FIELD_MASK)
                    .GET()
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("Avis Google : réponse {} de l'API Places : {}", response.statusCode(), response.body());
                nextRefresh = Instant.now().plus(Duration.ofMinutes(30));
                return;
            }
            cached = parse(response.body());
            nextRefresh = Instant.now().plus(cacheTtl);
        } catch (Exception e) {
            log.warn("Avis Google : récupération impossible ({})", e.getMessage());
            // Nouvel essai dans 30 minutes ; l'ancienne liste reste affichée.
            nextRefresh = Instant.now().plus(Duration.ofMinutes(30));
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
        }
    }

    GoogleReviews parse(String body) throws Exception {
        JsonNode root = mapper.readTree(body);
        List<GoogleReview> reviews = new ArrayList<>();
        for (JsonNode node : root.path("reviews")) {
            String text = node.path("text").path("text").asText("");
            if (text.isBlank()) {
                text = node.path("originalText").path("text").asText("");
            }
            if (text.isBlank()) {
                continue; // note sans commentaire : rien à afficher dans une carte
            }
            JsonNode author = node.path("authorAttribution");
            reviews.add(new GoogleReview(
                    author.path("displayName").asText("Client Google"),
                    emptyToNull(author.path("uri").asText("")),
                    emptyToNull(author.path("photoUri").asText("")),
                    node.path("rating").asInt(5),
                    text.strip(),
                    node.path("relativePublishTimeDescription").asText("")));
        }
        return new GoogleReviews(root.path("rating").asDouble(0), root.path("userRatingCount").asInt(0),
                emptyToNull(root.path("googleMapsUri").asText("")), List.copyOf(reviews));
    }

    private static String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
