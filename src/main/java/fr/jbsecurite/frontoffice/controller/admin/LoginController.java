package fr.jbsecurite.frontoffice.controller.admin;

import fr.jbsecurite.frontoffice.service.LoginLinkService;
import fr.jbsecurite.frontoffice.service.LoginRateLimiter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.regex.Pattern;

/**
 * Connexion à l'espace admin par lien envoyé par e-mail.
 *
 * <ol>
 *   <li>GET /login : saisie de l'adresse ;</li>
 *   <li>POST /login/lien : envoi du lien, même réponse (contenu, code, durée)
 *       que l'adresse soit la bonne ou non ;</li>
 *   <li>GET /login/valider : page de confirmation, ne connecte pas (les antivirus
 *       de messagerie ouvrent les liens tout seuls) ;</li>
 *   <li>POST /login/valider : consomme le lien et ouvre la session.</li>
 * </ol>
 */
@Controller
public class LoginController {

    private static final Logger log = LoggerFactory.getLogger(LoginController.class);
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int MAX_EMAIL_LENGTH = 190;

    private final LoginLinkService loginLinks;
    private final LoginRateLimiter rateLimiter;
    private final UserDetailsService userDetailsService;
    private final String adminEmail;
    private final long minResponseMillis;
    private final SecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();
    private final SecurityContextHolderStrategy contextHolder = SecurityContextHolder.getContextHolderStrategy();
    private final CsrfAuthenticationStrategy csrfRenewal = new CsrfAuthenticationStrategy(new HttpSessionCsrfTokenRepository());

    public LoginController(LoginLinkService loginLinks, LoginRateLimiter rateLimiter,
                           UserDetailsService userDetailsService,
                           @Value("${app.auth.admin-email}") String adminEmail,
                           @Value("${app.auth.min-response-ms:800}") long minResponseMillis) {
        this.loginLinks = loginLinks;
        this.rateLimiter = rateLimiter;
        this.userDetailsService = userDetailsService;
        this.adminEmail = adminEmail.strip();
        this.minResponseMillis = minResponseMillis;
    }

    @GetMapping("/login")
    public String login(Model model, CsrfToken csrf) {
        // Jeton CSRF créé avant le rendu (session ouverte avant l'envoi de la page).
        csrf.getToken();
        model.addAttribute("ttlMinutes", loginLinks.ttlMinutes());
        return "login";
    }

    @PostMapping("/login/lien")
    public String requestLink(@RequestParam(defaultValue = "") String email, HttpServletRequest request,
                              HttpServletResponse response, Model model, CsrfToken csrf) {
        long start = System.nanoTime();
        String ip = request.getRemoteAddr();
        String userAgent = userAgent(request);
        csrf.getToken();
        model.addAttribute("ttlMinutes", loginLinks.ttlMinutes());

        // Limite par IP vérifiée avant toute comparaison d'adresse.
        if (!rateLimiter.tryRequest(ip)) {
            log.info("Demande de lien de connexion bloquée : trop de demandes (IP {}, navigateur « {} »).", ip, userAgent);
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            model.addAttribute("limited", true);
            return "login";
        }
        String trimmed = email.strip();
        if (trimmed.length() > MAX_EMAIL_LENGTH || !EMAIL.matcher(trimmed).matches()) {
            response.setStatus(HttpStatus.BAD_REQUEST.value());
            model.addAttribute("invalidEmail", true);
            return "login";
        }

        loginLinks.requestLink(trimmed, ip, userAgent);
        waitUntil(start);
        return "redirect:/login?envoye";
    }

    @GetMapping("/login/valider")
    public String confirm(@RequestParam(required = false) String token, Model model,
                          HttpServletResponse response, CsrfToken csrf) {
        // Le jeton est dans l'URL : il ne doit pas partir vers un autre site.
        response.setHeader("Referrer-Policy", "no-referrer");
        csrf.getToken();
        if (!loginLinks.isValid(token)) {
            model.addAttribute("invalid", true);
            return "login-valider";
        }
        model.addAttribute("token", token);
        return "login-valider";
    }

    @PostMapping("/login/valider")
    public String signIn(@RequestParam(defaultValue = "") String token, HttpServletRequest request,
                         HttpServletResponse response, Model model) {
        response.setHeader("Referrer-Policy", "no-referrer");
        String ip = request.getRemoteAddr();
        String userAgent = userAgent(request);
        if (!loginLinks.consume(token)) {
            log.info("Lien de connexion refusé (IP {}, navigateur « {} »).", ip, userAgent);
            response.setStatus(HttpStatus.BAD_REQUEST.value());
            model.addAttribute("invalid", true);
            return "login-valider";
        }

        UserDetails admin = userDetailsService.loadUserByUsername(adminEmail);
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                admin, null, admin.getAuthorities());

        // Nouvel identifiant de session (fixation de session) et nouveau jeton CSRF.
        request.getSession(true);
        request.changeSessionId();
        csrfRenewal.onAuthentication(authentication, request, response);

        SecurityContext context = contextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        contextHolder.setContext(context);
        contextRepository.saveContext(context, request, response);

        log.info("Connexion à l'espace admin par lien (IP {}, navigateur « {} »).", ip, userAgent);
        return "redirect:/admin";
    }

    private static String userAgent(HttpServletRequest request) {
        String ua = request.getHeader("User-Agent");
        if (ua == null) {
            return "";
        }
        ua = ua.replaceAll("[\\r\\n]", " ");
        return ua.length() > 255 ? ua.substring(0, 255) : ua;
    }

    /** Durée de réponse identique, que l'adresse soit la bonne ou non. */
    private void waitUntil(long start) {
        long remaining = minResponseMillis - (System.nanoTime() - start) / 1_000_000;
        if (remaining > 0) {
            try {
                Thread.sleep(remaining);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
