package fr.jbsecurite.frontoffice.config;

import fr.jbsecurite.frontoffice.service.TwoFactorService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Tant que le code reçu par e-mail n'a pas été saisi, toute page /admin
 * renvoie vers l'écran « Entrez votre code ». Volontairement pas un @Component :
 * il n'est branché que dans la chaîne Spring Security (voir SecurityConfig).
 */
public class TwoFactorFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.startsWith("/admin") && TwoFactorService.isPending(request.getSession(false))) {
            response.sendRedirect(request.getContextPath() + "/login/code");
            return;
        }
        chain.doFilter(request, response);
    }
}
