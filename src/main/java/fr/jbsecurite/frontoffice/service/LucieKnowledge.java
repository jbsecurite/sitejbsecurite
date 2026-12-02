package fr.jbsecurite.frontoffice.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import org.springframework.core.io.ClassPathResource;

/**
 * Connaissances de Lucie : la consigne système à transmettre à l'IA
 * ({@code src/main/resources/lucie/system-prompt.txt}). Modifiez ce fichier
 * texte pour changer le ton de Lucie ou les informations qu'elle donne.
 */
public final class LucieKnowledge {

    private static final String SYSTEM_PROMPT_PATH = "lucie/system-prompt.txt";

    private static volatile String systemPrompt;

    private LucieKnowledge() {
    }

    public static String systemPrompt() {
        String prompt = systemPrompt;
        if (prompt == null) {
            try (InputStream in = new ClassPathResource(SYSTEM_PROMPT_PATH).getInputStream()) {
                prompt = new String(in.readAllBytes(), StandardCharsets.UTF_8).strip();
            } catch (IOException e) {
                throw new UncheckedIOException("Consigne de Lucie introuvable : " + SYSTEM_PROMPT_PATH, e);
            }
            systemPrompt = prompt;
        }
        return prompt;
    }
}
