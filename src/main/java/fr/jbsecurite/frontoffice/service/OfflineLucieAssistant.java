package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.model.ChatMessage;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/**
 * Réponses préparées, sans IA, utilisées tant qu'aucune IA n'est branchée
 * (voir {@link LucieAssistant}). Repère quelques mots-clés dans la dernière
 * question et oriente le visiteur vers la bonne page ou le bon numéro.
 */
public class OfflineLucieAssistant implements LucieAssistant {

    private record Answer(String text, String... keywords) {
    }

    /** Ordre significatif : la première réponse dont un mot-clé apparaît l'emporte. */
    private static final List<Answer> ANSWERS = List.of(
            new Answer("""
                    En cas de danger immédiat pour des personnes, appelez d'abord le 17 ou le 112. \
                    Notre ligne d'urgence JB Sécurité est joignable 24h/24 et 7j/7 au 07 86 74 77 59 : \
                    autour d'Amiens, nous pouvons intervenir en moins de 2 heures.""",
                    "urgen", "urgent", "vite", "immediat", "astreinte", "intrusion", "cambriol", "alarme", "maintenant"),
            new Answer("""
                    Nos tarifs dépendent du site, de la durée de la mission et du nombre d'agents. \
                    Le plus simple est de remplir notre formulaire de devis gratuit sur devis-contact.html : \
                    nous vous répondons rapidement avec une proposition adaptée.""",
                    "devis", "tarif", "prix", "cout", "combien", "budget", "cotation", "taux horaire"),
            new Answer("""
                    Pour vos événements (salons, concerts, soirées privées…), nous assurons le contrôle d'accès, \
                    le filtrage et la surveillance des lieux avec des équipes coordonnées. Prévenez-nous idéalement \
                    48 à 72 heures à l'avance et décrivez votre événement sur devis-contact.html.""",
                    "evenement", "evenementiel", "salon", "concert", "soiree", "festival", "mariage", "spectacle", "filtrage"),
            new Answer("""
                    Nos agents cynophiles (maîtres-chiens) renforcent la dissuasion et les rondes sur vos sites sensibles, \
                    de jour comme de nuit. Ils sont titulaires de la carte professionnelle CNAPS et de la qualification \
                    cynophile. Plus de détails sur nos-prestations.html.""",
                    "chien", "cynophile", "maitre"),
            new Answer("""
                    JB Sécurité ne réalise pas de protection rapprochée de personnes (garde du corps). \
                    En revanche, nous assurons l'accueil sécurisé et le contrôle des accréditations de vos invités \
                    (listes, badges, accès réservés) lors de vos réceptions et événements. Décrivez votre besoin sur devis-contact.html.""",
                    "vip", "protection rapprochee", "garde du corps", "accompagnement", "personnalite"),
            new Answer("""
                    Nos agents de sécurité incendie sont qualifiés SSIAP 1 et SSIAP 2 : prévention, rondes, \
                    gestion des alarmes et évacuation des établissements recevant du public. \
                    Voir nos-prestations.html pour en savoir plus.""",
                    "incendie", "ssiap", "feu", "evacuation"),
            new Answer("""
                    Tous nos agents sont titulaires d'une carte professionnelle CNAPS en cours de validité \
                    (CQP APS, qualification cynophile ou SSIAP selon les missions). Notre encadrement et notre \
                    déontologie sont présentés sur notre-equipe.html.""",
                    "cnaps", "carte pro", "agrement", "diplome", "qualifi", "formation", "deontolog", "equipe"),
            new Answer("""
                    Nous intervenons dans les Hauts-de-France et en Île-de-France : Amiens, Beauvais, Compiègne, \
                    Abbeville, Saint-Quentin, Arras, Lille, Roissy-CDG et la première couronne parisienne.""",
                    "zone", "secteur", "region", "ville", "ou intervenez", "deplac", "lille", "paris", "beauvais",
                    "compiegne", "arras", "abbeville", "saint-quentin", "roissy", "ile-de-france", "hauts-de-france"),
            new Answer("""
                    Vous pouvez nous joindre 24h/24 et 7j/7 : ligne d'urgence et WhatsApp 07 86 74 77 59, \
                    standard 09 80 26 55 90 ou par e-mail à contact@jbsecurite.fr. Nos bureaux sont situés \
                    53 avenue de l'Europe, Bureau 4 bis, 80080 Amiens.""",
                    "contact", "joindre", "telephone", "appeler", "numero", "mail", "adresse", "whatsapp", "horaire", "bureau"),
            new Answer("""
                    JB Sécurité propose : surveillance et gardiennage de sites, sécurité événementielle, \
                    agents cynophiles, accueil sécurisé et contrôle des accréditations, ainsi que la sécurité incendie \
                    SSIAP 1 et 2. Tout le détail est sur nos-prestations.html. Quel est votre besoin ?""",
                    "prestation", "service", "proposez", "faites", "offre", "gardiennage", "surveillance", "agent",
                    "chantier", "entrepot", "magasin", "commerce", "site"),
            new Answer("""
                    Je vous en prie ! N'hésitez pas si vous avez une autre question.""",
                    "merci"),
            new Answer("""
                    Bonjour ! Je peux vous présenter nos prestations, vous aider à demander un devis \
                    ou vous indiquer comment nous joindre en urgence. Que puis-je faire pour vous ?""",
                    "bonjour", "bonsoir", "salut", "hello"));

    private static final String FALLBACK = """
            Je n'ai pas encore la réponse à cette question. Notre équipe pourra vous renseigner : \
            standard 09 80 26 55 90 (24h/24), e-mail contact@jbsecurite.fr, ou formulaire sur devis-contact.html.""";

    @Override
    public String reply(List<ChatMessage> conversation) {
        String question = conversation.isEmpty() ? "" : normalize(conversation.get(conversation.size() - 1).content());
        for (Answer answer : ANSWERS) {
            for (String keyword : answer.keywords()) {
                if (question.contains(keyword)) {
                    return answer.text();
                }
            }
        }
        return FALLBACK;
    }

    /** Minuscules, sans accents ni apostrophes typographiques. */
    static String normalize(String text) {
        String lower = text == null ? "" : text.toLowerCase(Locale.FRENCH).replace('’', '\'');
        return Normalizer.normalize(lower, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    }
}
