package fr.jbsecurite.frontoffice.service;

import fr.jbsecurite.frontoffice.model.PageTextSchemas;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Informations légales et réseaux sociaux publiées depuis l'onglet
 * « Infos légales &amp; Réseaux » de l'éditeur de pages.
 *
 * Accessible depuis n'importe quel gabarit via {@code @siteInfo.current()} :
 * le pied de page en a besoin sur toutes les pages, y compris la page 404.
 */
@Service("siteInfo")
public class SiteInfoService {

    private final PageTextService pageTextService;

    public SiteInfoService(PageTextService pageTextService) {
        this.pageTextService = pageTextService;
    }

    public Map<String, String> current() {
        return pageTextService.getPublished(PageTextSchemas.INFOS_SLUG);
    }
}
