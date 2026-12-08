package picus.requests.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import picus.identity.infrastructure.SecurityConfiguration;
import picus.requests.application.RequestService;

@WebMvcTest(BancoController.class)
@Import(SecurityConfiguration.class)
class BancoRejectionErrorTests {

    @Autowired
    MockMvc mockMvc;

    @MockBean
    picus.organizations.api.MunicipalityDirectory directory;

    @MockBean
    picus.organizations.api.OrganizationQueryService organizations;

    @MockBean
    RequestService requests;

    @MockBean
    picus.requests.application.AppointmentService appointments;

    @Test
    @WithMockUser(roles = "OPERATORE_BANCO")
    void rejectWithDomainErrorReturnsToDetailWithMessage() throws Exception {
        UUID id = UUID.randomUUID();
        doThrow(new IllegalArgumentException("La nota non può contenere codici fiscali."))
            .when(requests).rejectRequest(eq(id), anyString());

        mockMvc.perform(post("/banco/requests/" + id + "/reject").with(csrf()).param("reason", "motivo"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/banco/requests/" + id))
            .andExpect(flash().attribute("error", "La nota non può contenere codici fiscali."));
    }

    @Test
    @WithMockUser(roles = "OPERATORE_BANCO")
    void acceptAndRefusalWithDomainErrorReturnToDetailWithMessage() throws Exception {
        UUID id = UUID.randomUUID();
        UUID proposalId = UUID.randomUUID();
        doThrow(new IllegalArgumentException("Proposta non in attesa.")).when(appointments).acceptForCentro(eq(id), any(), any());
        doThrow(new IllegalArgumentException("Proposta non in attesa.")).when(requests).recordProviderRefusal(eq(id), any());

        mockMvc.perform(post("/banco/requests/" + id + "/accept").with(csrf()).with(picus.requests.TestAppointments.params())
                .param("proposalId", proposalId.toString()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/banco/requests/" + id))
            .andExpect(flash().attribute("error", "Proposta non in attesa."));
        mockMvc.perform(post("/banco/requests/" + id + "/provider-refusal").with(csrf()).param("proposalId", proposalId.toString()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/banco/requests/" + id))
            .andExpect(flash().attribute("error", "Proposta non in attesa."));
    }

    @Test
    @WithMockUser(roles = "OPERATORE_BANCO")
    void proposeWithDomainErrorReturnsToDetailWithMessage() throws Exception {
        UUID id = UUID.randomUUID();
        UUID providerId = UUID.randomUUID();
        doThrow(new IllegalArgumentException("Selezionare un erogatore che offre la misura richiesta."))
            .when(requests).proposeToProvider(eq(id), any());

        mockMvc.perform(post("/banco/requests/" + id + "/propose").with(csrf()).param("providerId", providerId.toString()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/banco/requests/" + id))
            .andExpect(flash().attribute("error", "Selezionare un erogatore che offre la misura richiesta."));
    }
}
