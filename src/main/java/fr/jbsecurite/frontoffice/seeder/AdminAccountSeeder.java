package fr.jbsecurite.frontoffice.seeder;

import fr.jbsecurite.frontoffice.model.AdminAccount;
import fr.jbsecurite.frontoffice.repository.AdminAccountRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Compte unique du gérant. L'adresse vient de la configuration
 * (app.auth.admin-email / ADMIN_EMAIL) : c'est elle qui reçoit les liens de
 * connexion. Au démarrage, la ligne est créée si besoin, ou son adresse est
 * alignée sur la configuration.
 */
@Component
public class AdminAccountSeeder implements ApplicationRunner {

    private final AdminAccountRepository repository;
    private final JdbcTemplate jdbc;
    private final String adminEmail;

    public AdminAccountSeeder(AdminAccountRepository repository, JdbcTemplate jdbc,
                              @Value("${app.auth.admin-email}") String adminEmail) {
        this.repository = repository;
        this.jdbc = jdbc;
        this.adminEmail = adminEmail.strip();
    }

    @Override
    public void run(ApplicationArguments args) {
        // Les bases créées avant la connexion par lien gardaient un hash de mot de passe.
        jdbc.execute("ALTER TABLE admin_account DROP COLUMN IF EXISTS password_hash");

        AdminAccount account = repository.findById(1L).orElseGet(() -> {
            AdminAccount created = new AdminAccount();
            created.setId(1L);
            created.setFailedAttempts(0);
            return created;
        });
        if (adminEmail.equalsIgnoreCase(account.getEmail())) {
            return;
        }
        account.setEmail(adminEmail);
        account.setUpdatedAt(Instant.now());
        repository.save(account);
    }
}
