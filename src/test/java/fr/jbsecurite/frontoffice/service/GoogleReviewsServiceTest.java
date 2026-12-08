package fr.jbsecurite.frontoffice.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class GoogleReviewsServiceTest {

    @Test
    void notConfiguredReturnsNoReviews() {
        var service = new GoogleReviewsService("", "", 6, new ObjectMapper());
        assertThat(service.isConfigured()).isFalse();
        assertThat(service.reviews().isEmpty()).isTrue();
    }

    @Test
    void parsesPlacesApiResponse() throws Exception {
        var service = new GoogleReviewsService("key", "place", 6, new ObjectMapper());
        String body = """
                {"rating": 4.9, "userRatingCount": 23, "googleMapsUri": "https://maps.google.com/?cid=1",
                 "reviews": [
                   {"rating": 5, "relativePublishTimeDescription": "il y a 7 mois",
                    "text": {"text": "Je recommande vivement cette entreprise.", "languageCode": "fr"},
                    "authorAttribution": {"displayName": "Famille Sano", "uri": "https://www.google.com/maps/contrib/1"}},
                   {"rating": 4, "authorAttribution": {"displayName": "Sans texte"}}
                 ]}
                """;

        var reviews = service.parse(body);

        assertThat(reviews.rating()).isEqualTo(4.9);
        assertThat(reviews.total()).isEqualTo(23);
        assertThat(reviews.mapsUri()).isEqualTo("https://maps.google.com/?cid=1");
        assertThat(reviews.reviews()).hasSize(1);
        var first = reviews.reviews().get(0);
        assertThat(first.author()).isEqualTo("Famille Sano");
        assertThat(first.initial()).isEqualTo("F");
        assertThat(first.text()).isEqualTo("Je recommande vivement cette entreprise.");
        assertThat(first.relativeTime()).isEqualTo("il y a 7 mois");
        assertThat(first.photoUri()).isNull();
    }
}
