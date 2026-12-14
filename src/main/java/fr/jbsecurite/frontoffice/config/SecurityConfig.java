package fr.jbsecurite.frontoffice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;

/**
 * Le site vitrine reste public ; seul /admin/** exige une session authentifiée.
 * Pas de mot de passe : la session s'ouvre par un lien envoyé par e-mail
 * (voir LoginController). CSRF actif partout, session côté serveur.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // SAMEORIGIN (au lieu du DENY par défaut) : l'éditeur de pages affiche
                // l'aperçu du site public dans une iframe de la même origine.
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/admin/**").authenticated()
                        .requestMatchers("/login", "/login/lien", "/login/valider").permitAll()
                        .anyRequest().permitAll()
                )
                // Sans session, /admin renvoie vers la page de connexion.
                .exceptionHandling(e -> e.authenticationEntryPoint(new LoginUrlAuthenticationEntryPoint("/login")))
                .logout(logout -> logout
                        // Retour à la page de connexion, avec le message « Vous avez été déconnecté ».
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                );

        return http.build();
    }
}
