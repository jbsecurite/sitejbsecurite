package fr.jbsecurite.frontoffice.controller.admin;

import fr.jbsecurite.frontoffice.service.DashboardService;

import fr.jbsecurite.frontoffice.service.PasswordChangeService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final int MIN_PASSWORD_LENGTH = 14;

    private final PasswordChangeService passwordChangeService;
    private final DashboardService dashboardService;

    public AdminController(PasswordChangeService passwordChangeService, DashboardService dashboardService) {
        this.passwordChangeService = passwordChangeService;
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public String dashboard(Model model) {
        var pageCards = dashboardService.pageCards();
        model.addAttribute("quoteStats", dashboardService.quoteStats());
        model.addAttribute("lucieTotal", dashboardService.lucieTotal());
        model.addAttribute("mediaStats", dashboardService.mediaStats());
        model.addAttribute("pageCards", pageCards);
        model.addAttribute("pendingDrafts", dashboardService.pendingDrafts(pageCards));
        model.addAttribute("activity", dashboardService.activity());
        model.addAttribute("lastPublication", dashboardService.lastPublicationLabel());
        model.addAttribute("lastQuote", dashboardService.lastQuoteLabel());
        model.addAttribute("phones", dashboardService.contactPhones());
        model.addAttribute("siteUrl", org.springframework.web.servlet.support.ServletUriComponentsBuilder
                .fromCurrentContextPath().build().toUriString());
        return "admin/dashboard";
    }

    @GetMapping("/mot-de-passe")
    public String passwordForm() {
        return "admin/mot-de-passe";
    }

    @PostMapping("/mot-de-passe")
    public String changePassword(@RequestParam String currentPassword,
                                  @RequestParam String newPassword,
                                  @RequestParam String confirmPassword,
                                  RedirectAttributes redirectAttributes) {
        if (newPassword.length() < MIN_PASSWORD_LENGTH) {
            redirectAttributes.addFlashAttribute("error",
                    "Le nouveau mot de passe doit contenir au moins " + MIN_PASSWORD_LENGTH + " caractères.");
            return "redirect:/admin/mot-de-passe";
        }

        if (!newPassword.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("error", "La confirmation ne correspond pas au nouveau mot de passe.");
            return "redirect:/admin/mot-de-passe";
        }

        try {
            passwordChangeService.changePassword(currentPassword, newPassword);
            redirectAttributes.addFlashAttribute("success", "Mot de passe mis à jour avec succès.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/admin/mot-de-passe";
    }
}
