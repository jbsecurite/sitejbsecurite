package fr.jbsecurite.frontoffice.config;

import fr.jbsecurite.frontoffice.service.LucieAssistant;
import fr.jbsecurite.frontoffice.service.OfflineLucieAssistant;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Lucie répond avec {@link OfflineLucieAssistant} tant qu'aucune autre
 * implémentation de {@link LucieAssistant} n'est déclarée : ajouter un
 * {@code @Component} branché sur une IA suffit à prendre le relais.
 */
@Configuration
public class LucieConfig {

    @Bean
    @ConditionalOnMissingBean(LucieAssistant.class)
    public LucieAssistant offlineLucieAssistant() {
        return new OfflineLucieAssistant();
    }
}
