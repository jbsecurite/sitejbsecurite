package fr.jbsecurite.frontoffice.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Tâches planifiées (ex. purge quotidienne des liens de connexion). */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
