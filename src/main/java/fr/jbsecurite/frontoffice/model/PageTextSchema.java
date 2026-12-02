package fr.jbsecurite.frontoffice.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Description des textes modifiables d'une page « simple » (Nos Prestations,
 * Notre Équipe, Devis &amp; Contact) : sections repliables de l'Éditeur
 * Front-End, champs et texte d'origine du site (utilisé tant que le gérant
 * n'a rien modifié, et pour tout champ ajouté dans une mise à jour ultérieure).
 */
public record PageTextSchema(String slug, String label, String publicPath, String view, List<Section> sections) {

    public record Section(String title, String subtitle, List<Field> fields) {
    }

    /**
     * @param group     intertitre affiché au-dessus du champ dans le formulaire
     *                  (ex. « Carte 2 »), {@code null} = même groupe que le précédent
     * @param multiline zone de texte plutôt que champ sur une ligne
     */
    public record Field(String key, String label, String group, String defaultValue, boolean multiline, int maxLength) {
    }

    public List<Field> fields() {
        return sections.stream().flatMap(section -> section.fields().stream()).toList();
    }

    public Map<String, String> defaults() {
        Map<String, String> defaults = new LinkedHashMap<>();
        fields().forEach(field -> defaults.put(field.key(), field.defaultValue()));
        return defaults;
    }

    /** Premier champ de la page (titre de l'introduction), affiché dans l'historique. */
    public String headlineKey() {
        return sections.get(0).fields().get(0).key();
    }
}
