package fr.jbsecurite.frontoffice.model;

import java.util.List;

public record HomeContent(
        Hero hero,
        List<Metric> metrics,
        List<ServiceOffer> services,
        List<Testimonial> testimonials,
        LegalFooter legal
) {
}
