package fr.jbsecurite.frontoffice.model;

public record Testimonial(
        String id,
        String author,
        String company,
        String quote,
        int rating,
        boolean published,
        int position
) {
}
