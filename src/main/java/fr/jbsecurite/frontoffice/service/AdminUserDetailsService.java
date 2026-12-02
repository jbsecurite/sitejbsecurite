package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.model.AdminAccount;
import fr.jbsecurite.frontoffice.repository.AdminAccountRepository;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Chargement du compte administrateur unique. Aucun bean UserDetailsService
 * n'est déclaré ailleurs : Spring Security détecte automatiquement ce
 * @Service comme UserDetailsService (avec le PasswordEncoder de SecurityConfig).
 */
@Service
public class AdminUserDetailsService implements UserDetailsService {

    private final AdminAccountRepository repository;

    public AdminUserDetailsService(AdminAccountRepository repository) {
        this.repository = repository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        AdminAccount account = repository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("Compte administrateur introuvable"));

        return User.withUsername(account.getEmail())
                .password(account.getPasswordHash())
                .authorities("ROLE_ADMIN")
                .accountLocked(account.isLocked())
                .build();
    }
}
