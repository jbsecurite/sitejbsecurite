package fr.jbsecurite.frontoffice.controller.admin;

import fr.jbsecurite.frontoffice.service.TwoFactorService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Écran « Entrez le code reçu par e-mail », deuxième étape de la connexion. */
@Controller
public class TwoFactorController {

    private final TwoFactorService twoFactor;

    public TwoFactorController(TwoFactorService twoFactor) {
        this.twoFactor = twoFactor;
    }

    @GetMapping("/login/code")
    public String form(HttpSession session, Model model) {
        if (!TwoFactorService.isPending(session)) {
            return "redirect:/admin/pages";
        }
        model.addAttribute("recipient", twoFactor.maskedRecipient());
        model.addAttribute("validityMinutes", TwoFactorService.VALIDITY.toMinutes());
        return "login-code";
    }

    @PostMapping("/login/code")
    public String verify(@RequestParam(name = "code", required = false) String code,
                         HttpServletRequest request, RedirectAttributes redirect) {
        HttpSession session = request.getSession(false);
        if (!TwoFactorService.isPending(session)) {
            return "redirect:/admin/pages";
        }
        switch (twoFactor.verify(session, code)) {
            case OK -> {
                return "redirect:/admin/pages";
            }
            case EXPIRED -> redirect.addFlashAttribute("error",
                    "Ce code a expiré. Cliquez sur « Renvoyer un code » pour en recevoir un nouveau.");
            case LOCKED -> {
                // Trop d'essais : on ferme la session, il faut repartir du mot de passe.
                SecurityContextHolder.clearContext();
                session.invalidate();
                return "redirect:/login?locked";
            }
            case WRONG -> redirect.addFlashAttribute("error", "Code incorrect. Il vous reste "
                    + twoFactor.remainingAttempts(session) + " essai(s).");
        }
        return "redirect:/login/code";
    }

    @PostMapping("/login/code/renvoyer")
    public String resend(HttpSession session, RedirectAttributes redirect) {
        if (!TwoFactorService.isPending(session)) {
            return "redirect:/admin/pages";
        }
        if (twoFactor.resend(session)) {
            redirect.addFlashAttribute("success", "Un nouveau code vient d'être envoyé.");
        } else {
            redirect.addFlashAttribute("error", "Patientez une minute avant de demander un nouveau code.");
        }
        return "redirect:/login/code";
    }
}
