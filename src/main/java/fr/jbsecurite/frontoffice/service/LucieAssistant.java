package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.model.ChatMessage;

import java.util.List;

/**
 * Le « cerveau » de Lucie : reçoit la conversation, renvoie la réponse.
 *
 * <h2>Brancher une IA (Claude, Vercel AI…)</h2>
 * Créez une classe annotée {@code @Component} qui implémente cette interface,
 * par exemple {@code ClaudeLucieAssistant} :
 * <ul>
 *   <li>consigne système : {@link LucieKnowledge#systemPrompt()} (le texte de
 *       {@code src/main/resources/lucie/system-prompt.txt}) ;</li>
 *   <li>messages : la liste reçue, déjà nettoyée et bornée par le contrôleur,
 *       au format {@code role}/{@code content} attendu par ces API ;</li>
 *   <li>clé d'API : à lire depuis une variable d'environnement, jamais en dur.</li>
 * </ul>
 * Dès qu'une telle classe existe, elle remplace automatiquement
 * {@link OfflineLucieAssistant} (voir {@link LucieConfig}) : rien d'autre à
 * modifier, ni le widget ni le contrôleur.
 */
public interface LucieAssistant {

    /**
     * @param conversation messages échangés, du plus ancien au plus récent ; le
     *                     dernier est toujours la question du visiteur
     * @return la réponse de Lucie, en texte brut
     * @throws LucieUnavailableException si le service d'IA ne répond pas
     */
    String reply(List<ChatMessage> conversation);
}
