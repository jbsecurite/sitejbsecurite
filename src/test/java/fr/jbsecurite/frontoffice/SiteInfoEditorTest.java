package fr.jbsecurite.frontoffice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Onglet « Infos légales & Réseaux » : mentions légales et pied de page modifiables depuis le back-office. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:siteinfo;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class SiteInfoEditorTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser
    void editorHasLegalInfoTab() throws Exception {
        mockMvc.perform(get("/admin/pages"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-panel=\"infos\"")))
                .andExpect(content().string(containsString("id=\"tp-infos-siren\"")))
                .andExpect(content().string(containsString("id=\"tp-infos-instagramUrl\"")));
    }

    @Test
    void publicPagesShowDefaultLegalInfo() throws Exception {
        mockMvc.perform(get("/mentions-legales.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("931 108 823 00028")))
                .andExpect(content().string(containsString("AUT-080-2123-10-29-20240955140")));
        mockMvc.perform(get("/index.html"))
                .andExpect(content().string(containsString("SIRET 931 108 823 00028")))
                .andExpect(content().string(containsString("https://www.facebook.com/people/JB-Secu/61579480097419/")));
    }

    @Test
    @WithMockUser
    void publishedValuesReachFooterAndLegalPage() throws Exception {
        mockMvc.perform(post("/admin/pages/infos/draft").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"siren\":\"111 222 333\",\"instagramUrl\":\"https://www.instagram.com/test_jb/\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/admin/pages/infos/publish").with(csrf()))
                .andExpect(redirectedUrl("/admin/pages?onglet=infos"))
                .andExpect(flash().attributeExists("publishSuccess"));

        mockMvc.perform(get("/mentions-legales.html"))
                .andExpect(content().string(containsString("111 222 333")));
        mockMvc.perform(get("/nos-prestations.html"))
                .andExpect(content().string(containsString("SIREN 111 222 333")))
                .andExpect(content().string(containsString("https://www.instagram.com/test_jb/")));
    }

    @Test
    @WithMockUser
    void invalidSocialLinkBlocksPublication() throws Exception {
        mockMvc.perform(post("/admin/pages/infos/draft").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"facebookUrl\":\"facebook point com\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/admin/pages/infos/publish").with(csrf()))
                .andExpect(redirectedUrl("/admin/pages?onglet=infos"))
                .andExpect(flash().attributeExists("publishErrors"));
    }
}
