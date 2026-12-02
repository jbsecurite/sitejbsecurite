package fr.jbsecurite.frontoffice.model;

import java.util.Map;
import java.util.Set;

/**
 * Valeurs acceptées pour les choix du formulaire de devis (mêmes valeurs que
 * dans devis-contact.html). Tout ce qui sort de ces listes est refusé : on ne
 * stocke jamais un libellé fourni librement par le navigateur.
 */
public final class QuoteOptions {

    public static final String URGENCE_24H_LABEL = "Intervention Immédiate (<24h)";

    public static final Map<String, String> MISSIONS = Map.of(
            "gardiennage", "Gardiennage & Surveillance",
            "evenementiel", "Sécurité Événementielle",
            "maitre_chien", "Maître-Chien Cynophile",
            "controle_acces", "Contrôle d'Accès & Filtrage");

    public static final Map<String, String> URGENCES = Map.of(
            "urgence_24h", URGENCE_24H_LABEL,
            "ponctuel", "Mission Ponctuelle",
            "contrat_annuel", "Contrat Cadre / Annuel");

    public static final Set<String> ZONES = Set.of(
            "Amiens Métropole", "Hauts-de-France", "Île-de-France", "Autre secteur");

    public static final Set<String> EFFECTIFS = Set.of(
            "1 agent", "2 à 4 agents", "5 à 10 agents", "+10 agents");

    private QuoteOptions() {
    }
}
