package fr.jbsecurite.frontoffice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import fr.jbsecurite.frontoffice.service.TwoFactorService;

/**
 * Le site vitrine reste public ; seul /admin/** exige une session authentifiée.
 * Pas de CSRF désactivé, pas de JWT/OAuth : authentification par formulaire
 * classique avec session côté serveur (un seul compte, voir AdminAccount).
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, TwoFactorService twoFactor) throws Exception {
        http
                // Double authentification : après le mot de passe, /admin reste
                // fermé tant que le code reçu par e-mail n'a pas été saisi.
                .addFilterAfter(new TwoFactorFilter(), AuthorizationFilter.class)
                // SAMEORIGIN (au lieu du DENY par défaut) : l'éditeur de pages affiche
                // l'aperçu du site public dans une iframe de la même origine.
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/admin/**").authenticated()
                        .anyRequest().permitAll()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .successHandler((request, response, authentication) -> {
                            if (twoFactor.isEnabled()) {
                                twoFactor.start(request.getSession());
                                response.sendRedirect(request.getContextPath() + "/login/code");
                            } else {
                                response.sendRedirect(request.getContextPath() + "/admin/pages");
                            }
                        })
                        .failureUrl("/login?error")
                        .permitAll()
                )
                .logout(logout -> logout
                        // Retour à la page de connexion, avec le message « Vous êtes déconnecté ».
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                );

        return http.build();
    }
}
