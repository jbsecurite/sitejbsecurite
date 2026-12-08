package fr.jbsecurite.frontoffice.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.jbsecurite.frontoffice.model.ChatMessage;
import java.util.List;
import org.junit.jupiter.api.Test;

class KnowledgeBaseLucieAssistantTest {

    private final KnowledgeBaseLucieAssistant lucie = new KnowledgeBaseLucieAssistant(new ObjectMapper());

    private LucieAssistant.LucieReply ask(String question) {
        return lucie.answer(List.of(new ChatMessage(ChatMessage.USER, question)));
    }

    @Test
    void loadsTheWholeKnowledgeBase() {
        assertThat(lucie.size()).isEqualTo(216);
    }

    @Test
    void answersFromKeywordsWithFollowUpSuggestions() {
        var reply = ask("Vous gardiennez les chantiers BTP ?");
        assertThat(reply.text()).containsIgnoringCase("chantier");
        assertThat(reply.suggestions()).isNotEmpty();
    }

    @Test
    void aClickedSuggestionGetsItsExactAnswer() {
        var reply = ask("Quel est votre numero de telephone ?");
        assertThat(reply.text()).contains("09 80 26 55 90");
    }

    @Test
    void unknownQuestionsLeadToTheTeam() {
        var reply = ask("xyzzy plouf");
        assertThat(reply.text()).contains("09 80 26 55 90");
        assertThat(reply.suggestions()).isNotEmpty();
    }
}
