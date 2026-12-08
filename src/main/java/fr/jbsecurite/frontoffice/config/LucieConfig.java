package fr.jbsecurite.frontoffice.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.jbsecurite.frontoffice.service.KnowledgeBaseLucieAssistant;
import fr.jbsecurite.frontoffice.service.LucieAssistant;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Lucie répond avec sa base de connaissances locale
 * ({@link KnowledgeBaseLucieAssistant}) tant qu'aucune autre implémentation de
 * {@link LucieAssistant} n'est déclarée : ajouter un {@code @Component} branché
 * sur une IA suffit à prendre le relais.
 */
@Configuration
public class LucieConfig {

    @Bean
    @ConditionalOnMissingBean(LucieAssistant.class)
    public LucieAssistant knowledgeBaseLucieAssistant(ObjectMapper mapper) {
        return new KnowledgeBaseLucieAssistant(mapper);
    }
}
