package fr.jbsecurite.frontoffice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminPagesEditorTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser
    void pagesEditorRendersWithoutLivePreview() throws Exception {
        mockMvc.perform(get("/admin/pages"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("preview-frame"))))
                .andExpect(content().string(not(containsString("Rendu client en direct"))))
                .andExpect(content().string(containsString("Éditeur Front-End")));
    }
}
