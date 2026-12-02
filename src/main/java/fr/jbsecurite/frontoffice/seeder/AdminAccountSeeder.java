package fr.jbsecurite.frontoffice.seeder;

import fr.jbsecurite.frontoffice.model.AdminAccount;
import fr.jbsecurite.frontoffice.repository.AdminAccountRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Crée le compte unique du gérant au premier démarrage, à partir de
 * app.admin.email / app.admin.password-hash. Si une ligne existe déjà en
 * base, elle n'est jamais modifiée : le mot de passe stocké est la source
 * de vérité (un changement de mot de passe se fait via /admin/mot-de-passe).
 */
@Component
public class AdminAccountSeeder implements ApplicationRunner {

    private final AdminAccountRepository repository;
    private final String adminEmail;
    private final String adminPasswordHash;

    public AdminAccountSeeder(AdminAccountRepository repository,
                               @Value("${app.admin.email}") String adminEmail,
                               @Value("${app.admin.password-hash}") String adminPasswordHash) {
        this.repository = repository;
        this.adminEmail = adminEmail;
        this.adminPasswordHash = adminPasswordHash;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) {
            return;
        }

        AdminAccount account = new AdminAccount();
        account.setId(1L);
        account.setEmail(adminEmail);
        account.setPasswordHash(adminPasswordHash);
        account.setFailedAttempts(0);
        account.setUpdatedAt(Instant.now());
        repository.save(account);
    }
}
