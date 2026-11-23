package picus.communications.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BancoCommunicationControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(roles = "OPERATORE_OPT")
    void deniesAccessToNonBancoUsers() throws Exception {
        mockMvc.perform(get("/banco/communications"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails("operatore-banco")
    void allowsAccessAndCreatesCommunicationForBancoUser() throws Exception {
        mockMvc.perform(get("/banco/communications"))
                .andExpect(status().isOk())
                .andExpect(view().name("communications/banco-list"));

        mockMvc.perform(post("/banco/communications")
                        .with(csrf())
                        .param("title", "Avviso di Prova")
                        .param("content", "Contenuto del messaggio")
                        .param("recipientGroup", "ALL_OPTS"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/banco/communications"));
    }
}