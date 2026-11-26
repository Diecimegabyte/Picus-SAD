package picus.providers.web;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import picus.catalog.api.CatalogQueryService;
import picus.identity.infrastructure.SecurityConfiguration;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.api.OrganizationQueryService;
import picus.providers.application.OperatorSheetService;

/** Due invii contemporanei della stessa scheda: il secondo torna al form con un messaggio, non un HTTP 500. */
@WebMvcTest(OperatorSheetController.class)
@Import(SecurityConfiguration.class)
class OperatorSheetDuplicateTests {

    @Autowired MockMvc mvc;
    @MockBean OperatorSheetService sheets;
    @MockBean CatalogQueryService catalog;
    @MockBean OrganizationQueryService organizations;
    @MockBean MunicipalityDirectory directory;

    @Test
    @WithMockUser(roles = "OPERATORE_BANCO")
    void concurrentDuplicateIsAFormError() throws Exception {
        when(sheets.createBancoOperatorSheet(any()))
            .thenThrow(new DataIntegrityViolationException("uk_operator_sheet_account"));

        mvc.perform(post("/banco/operators/new").with(csrf())
                .param("tipo", "BANCO").param("accountUserId", UUID.randomUUID().toString())
                .param("qualification", "Educatore").param("inPerson", "true"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Questo operatore ha già una scheda.")));
    }
}
