package picus.identity.web;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import picus.identity.application.PasswordService;
import picus.identity.infrastructure.SecurityConfiguration;

@WebMvcTest(ChangePasswordController.class)
@Import(SecurityConfiguration.class)
class ChangePasswordRevokedTests {

    @Autowired
    MockMvc mockMvc;

    @MockBean
    PasswordService passwordService;

    @Test
    @WithMockUser(username = "operatore-banco", roles = "OPERATORE_BANCO")
    void revokedAccountGetsAFormErrorInsteadOfServerError() throws Exception {
        doThrow(new IllegalStateException("L'account è revocato e non si può modificare"))
            .when(passwordService).changePassword(anyString(), any(), any());

        mockMvc.perform(post("/account/password").with(csrf())
                .param("currentPassword", "password-attuale")
                .param("newPassword", "nuova-password-lunga")
                .param("confirmPassword", "nuova-password-lunga"))
            .andExpect(status().isOk())
            .andExpect(view().name("identity/change-password"))
            .andExpect(content().string(containsString("non si può modificare")));
    }
}
