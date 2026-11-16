package picus.providers.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.identity.infrastructure.SecurityConfiguration;
import picus.providers.api.OfferedMeasureView;
import picus.providers.api.WeeklySlotView;
import picus.providers.application.DeclareOfferedMeasureCommand;
import picus.providers.application.OfferedMeasureService;

@WebMvcTest(OfferedMeasureController.class)
@Import(SecurityConfiguration.class)
class OfferedMeasureControllerTests {

    @Autowired
    MockMvc mockMvc;

    @MockBean
    OfferedMeasureService offeredMeasureService;

    @MockBean
    CatalogQueryService catalogQueryService;

    @Test
    @WithMockUser(roles = "OPERATORE_OPT")
    void listOfferedMeasuresReturnsViewWithItalianDays() throws Exception {
        UUID measureId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        when(offeredMeasureService.myOfferedMeasures()).thenReturn(List.of(
            new OfferedMeasureView(UUID.randomUUID(), orgId, measureId, "Accoglienza", Set.of(new WeeklySlotView(DayOfWeek.MONDAY, "MATTINA")))
        ));
        when(catalogQueryService.activeMeasures()).thenReturn(List.of(
            new MeasureView(measureId, "Accoglienza", "Descrizione")
        ));

        mockMvc.perform(get("/opt/measures"))
            .andExpect(status().isOk())
            .andExpect(view().name("providers/offered-measures"))
            .andExpect(content().string(containsString("Accoglienza")))
            .andExpect(content().string(containsString("Lunedì")))
            .andExpect(content().string(containsString("Modifica")));
    }

    @Test
    @WithMockUser(roles = "OPERATORE_OPT")
    void showNewFormReturnsDetailViewWithAllCheckboxes() throws Exception {
        String content = mockMvc.perform(get("/opt/measures/new"))
            .andExpect(status().isOk())
            .andExpect(view().name("providers/offered-measures-detail"))
            .andReturn().getResponse().getContentAsString();

        // Count occurrences of checkbox inputs
        int checkboxCount = countMatches(content, "type=\"checkbox\"");
        assertThat(checkboxCount).isEqualTo(14); // 7 days * 2 time slots
        assertThat(content).contains("Lunedì");
        assertThat(content).contains("Domenica");
    }

    @Test
    @WithMockUser(roles = "OPERATORE_OPT")
    void showEditFormReturnsPrepopulatedView() throws Exception {
        UUID measureId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        when(offeredMeasureService.findMine(measureId)).thenReturn(Optional.of(
            new OfferedMeasureView(UUID.randomUUID(), orgId, measureId, "Accoglienza", Set.of(new WeeklySlotView(DayOfWeek.FRIDAY, "POMERIGGIO")))
        ));

        mockMvc.perform(get("/opt/measures/" + measureId + "/edit"))
            .andExpect(status().isOk())
            .andExpect(view().name("providers/offered-measures-detail"))
            .andExpect(content().string(containsString("value=\"FRIDAY_POMERIGGIO\"")))
            .andExpect(content().string(containsString("checked=\"checked\"")));
    }

    @Test
    @WithMockUser(roles = "OPERATORE_OPT")
    void editFormLocksMeasureAndShowsItsNameEvenIfInactive() throws Exception {
        UUID measureId = UUID.randomUUID();
        when(offeredMeasureService.findMine(measureId)).thenReturn(Optional.of(
            new OfferedMeasureView(UUID.randomUUID(), UUID.randomUUID(), measureId, "Accoglienza", Set.of(new WeeklySlotView(DayOfWeek.MONDAY, "MATTINA")))
        ));

        mockMvc.perform(get("/opt/measures/" + measureId + "/edit"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Accoglienza")))
            .andExpect(content().string(containsString("name=\"measureId\"")))
            .andExpect(content().string(not(containsString("<select id=\"measureId\""))));
    }

    @Test
    @WithMockUser(roles = "OPERATORE_OPT")
    void showEditFormForUnknownMeasureReturnsNotFound() throws Exception {
        UUID measureId = UUID.randomUUID();
        when(offeredMeasureService.findMine(measureId)).thenReturn(Optional.empty());

        mockMvc.perform(get("/opt/measures/" + measureId + "/edit"))
            .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "OPERATORE_OPT")
    void declareMultipleSlotsRedirectsOnSuccess() throws Exception {
        UUID measureId = UUID.randomUUID();

        mockMvc.perform(post("/opt/measures")
                .with(csrf())
                .param("measureId", measureId.toString())
                .param("selectedSlots", "MONDAY_MATTINA")
                .param("selectedSlots", "FRIDAY_POMERIGGIO"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/opt/measures"));

        ArgumentCaptor<DeclareOfferedMeasureCommand> captor = ArgumentCaptor.forClass(DeclareOfferedMeasureCommand.class);
        verify(offeredMeasureService).declareOfferedMeasure(captor.capture());
        DeclareOfferedMeasureCommand command = captor.getValue();
        assertThat(command.measureId()).isEqualTo(measureId);
        assertThat(command.slots()).hasSize(2);
    }

    @Test
    @WithMockUser(roles = "OPERATORE_OPT")
    void invalidSlotIsShownAsFormErrorAndNothingIsSaved() throws Exception {
        mockMvc.perform(post("/opt/measures").with(csrf())
                .param("measureId", UUID.randomUUID().toString())
                .param("selectedSlots", "MONDAY_SERA"))
            .andExpect(status().isOk())
            .andExpect(view().name("providers/offered-measures-detail"))
            .andExpect(content().string(containsString("Fascia oraria non valida")));

        verify(offeredMeasureService, never()).declareOfferedMeasure(any());
    }

    @Test
    @WithMockUser(roles = "OPERATORE_OPT")
    void deleteMeasureRedirects() throws Exception {
        UUID measureId = UUID.randomUUID();

        mockMvc.perform(post("/opt/measures/" + measureId + "/delete").with(csrf()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/opt/measures"));

        verify(offeredMeasureService).removeOfferedMeasure(measureId);
    }

    @Test
    void unauthenticatedAccessRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/opt/measures"))
            .andExpect(status().is3xxRedirection());
    }

    @ParameterizedTest
    @ValueSource(strings = {"OPERATORE_BANCO", "AMMINISTRATORE_ACCOUNT", "OPERATORE_PAGATO_DAL_BANCO"})
    void otherRolesCannotReadOrChangeOptDeclarations(String role) throws Exception {
        mockMvc.perform(get("/opt/measures").with(user("altro-ruolo").roles(role)))
            .andExpect(status().isForbidden());
        mockMvc.perform(post("/opt/measures").with(user("altro-ruolo").roles(role)).with(csrf()))
            .andExpect(status().isForbidden());
        verifyNoInteractions(offeredMeasureService);
    }

    @Test
    @WithMockUser(roles = "OPERATORE_OPT")
    void declarationWithoutCsrfIsRejectedBeforeTheService() throws Exception {
        mockMvc.perform(post("/opt/measures"))
            .andExpect(status().isForbidden());
        verifyNoInteractions(offeredMeasureService);
    }

    private int countMatches(String text, String substring) {
        int count = 0;
        int idx = 0;
        while ((idx = text.indexOf(substring, idx)) != -1) {
            count++;
            idx += substring.length();
        }
        return count;
    }
}
