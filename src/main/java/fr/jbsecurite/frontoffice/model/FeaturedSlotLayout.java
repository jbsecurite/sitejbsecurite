package fr.jbsecurite.frontoffice.model;

/**
 * Répartition fixe des 10 emplacements « Photos mises en avant » dans la galerie
 * publique : le format (grande, haute, large, normale) appartient à l'emplacement,
 * pas à la photo. Une photo déposée à la place d'une autre s'affiche donc exactement
 * au même format, et la mosaïque garde toujours la même répartition.
 */
public final class FeaturedSlotLayout {

    /** Format de chaque emplacement, dans l'ordre (null = format normal). */
    private static final String[] SLOT_SIZES = {
            "big", "tall", "tall", "wide", "tall", "tall", "wide", "tall", null, "tall"
    };

    private FeaturedSlotLayout() {
    }

    /** Format de l'emplacement {@code slot} ; {@code null} si hors des emplacements. */
    public static String sizeOf(Integer slot) {
        if (slot == null || slot < 0 || slot >= SLOT_SIZES.length) {
            return null;
        }
        return SLOT_SIZES[slot];
    }

    public static boolean isSlot(Integer slot) {
        return slot != null && slot >= 0 && slot < SLOT_SIZES.length;
    }
}
