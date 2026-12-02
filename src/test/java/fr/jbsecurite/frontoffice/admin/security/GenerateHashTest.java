package fr.jbsecurite.frontoffice.admin.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Utilitaire : modifiez RAW_PASSWORD ci-dessous avec votre futur mot de passe
 * (14 caractères minimum), lancez :
 *   mvn test -Dtest=GenerateHashTest
 * et copiez le hash affiché dans la variable d'environnement ADMIN_PASSWORD_HASH.
 * Ne committez jamais ce mot de passe en clair ni le hash réel du gérant.
 */
class GenerateHashTest {

    private static final String RAW_PASSWORD = "ChangeMoiMaintenant2024!";

    @Test
    void generateHash() {
        String hash = new BCryptPasswordEncoder().encode(RAW_PASSWORD);
        System.out.println("BCrypt hash : " + hash);
    }
}
