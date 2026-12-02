package fr.jbsecurite.frontoffice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

/**
 * Sert les fichiers de la médiathèque (hors classpath, dossier écrit à
 * l'exécution) sous /media/**. Les assets d'origine du site restent dans
 * src/main/resources/static et ne passent pas par ici.
 */
@Configuration
public class MediaWebConfig implements WebMvcConfigurer {

    private final String uploadDir;

    public MediaWebConfig(@Value("${app.media.upload-dir}") String uploadDir) {
        this.uploadDir = uploadDir;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = "file:" + Path.of(uploadDir).toAbsolutePath().normalize() + "/";
        registry.addResourceHandler("/media/**").addResourceLocations(location);
    }
}
