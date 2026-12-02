package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.model.AdminAccount;
import fr.jbsecurite.frontoffice.repository.AdminAccountRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class PasswordChangeService {

    private static final long ADMIN_ACCOUNT_ID = 1L;

    private final AdminAccountRepository repository;
    private final PasswordEncoder passwordEncoder;

    public PasswordChangeService(AdminAccountRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Vérifie le mot de passe actuel puis enregistre le nouveau hash.
     * La validation de longueur/confirmation est faite en amont par l'appelant.
     *
     * @throws IllegalArgumentException si le mot de passe actuel est incorrect
     */
    @Transactional
    public void changePassword(String currentPassword, String newPassword) {
        AdminAccount account = repository.findById(ADMIN_ACCOUNT_ID)
                .orElseThrow(() -> new IllegalStateException("Compte administrateur introuvable"));

        if (!passwordEncoder.matches(currentPassword, account.getPasswordHash())) {
            throw new IllegalArgumentException("Mot de passe actuel incorrect.");
        }

        account.setPasswordHash(passwordEncoder.encode(newPassword));
        account.setUpdatedAt(Instant.now());
    }
}
