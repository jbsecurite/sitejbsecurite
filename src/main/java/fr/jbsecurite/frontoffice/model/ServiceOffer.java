package fr.jbsecurite.frontoffice.model;

public record ServiceOffer(
        String id,
        String icon,
        String title,
        String description,
        boolean visible,
        int position,
        String imageSlot
) {
}
