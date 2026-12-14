package fr.jbsecurite.frontoffice.controller.admin;

import fr.jbsecurite.frontoffice.service.DashboardService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final DashboardService dashboardService;

    public AdminController(DashboardService dashboardService) {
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
}
