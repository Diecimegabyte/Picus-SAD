package picus.providers.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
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
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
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
import picus.providers.application.WeeklySlotDto;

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
            new OfferedMeasureView(UUID.randomUUID(), orgId, measureId, "Accoglienza",
                List.of(new WeeklySlotView(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(13, 0))))
        ));
        when(catalogQueryService.activeMeasures()).thenReturn(List.of(
            new MeasureView(measureId, "Accoglienza", "Descrizione")
        ));

        mockMvc.perform(get("/opt/measures"))
            .andExpect(status().isOk())
            .andExpect(view().name("providers/offered-measures"))
            .andExpect(content().string(containsString("Accoglienza")))
            .andExpect(content().string(containsString("Lunedì 08:00–13:00")))
            .andExpect(content().string(containsString("Modifica")));
    }

    @Test
    @WithMockUser(roles = "OPERATORE_OPT")
    void showNewFormReturnsDetailViewWithBlankSlotRows() throws Exception {
        String content = mockMvc.perform(get("/opt/measures/new"))
            .andExpect(status().isOk())
            .andExpect(view().name("providers/offered-measures-detail"))
            .andReturn().getResponse().getContentAsString();

        // 7 righe vuote (una per giorno) x (giorno, dalle, alle), più quelle dei <template> con il segnaposto __i__
        assertThat(countMatches(content, "class=\"slot-day-toggle\"")).isEqualTo(7);
        assertThat(Pattern.compile("name=\"slotRows\\[\\d+\\]").matcher(content).results().count()).isEqualTo(7 * 3);
        assertThat(countMatches(content, "type=\"time\"")).isEqualTo(7 * 2 * 2);
        assertThat(content).contains("Lunedì");
        assertThat(content).contains("Domenica");
    }

    @Test
    @WithMockUser(roles = "OPERATORE_OPT")
    void showEditFormReturnsPrepopulatedView() throws Exception {
        UUID measureId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        when(offeredMeasureService.findMine(measureId)).thenReturn(Optional.of(
            new OfferedMeasureView(UUID.randomUUID(), orgId, measureId, "Accoglienza",
                List.of(new WeeklySlotView(DayOfWeek.FRIDAY, LocalTime.of(14, 0), LocalTime.of(18, 30))))
        ));

        mockMvc.perform(get("/opt/measures/" + measureId + "/edit"))
            .andExpect(status().isOk())
            .andExpect(view().name("providers/offered-measures-detail"))
            .andExpect(content().string(containsString("value=\"14:00\"")))
            .andExpect(content().string(containsString("value=\"18:30\"")));
    }

    @Test
    @WithMockUser(roles = "OPERATORE_OPT")
    void editFormChecksOnlyTheDaysWithSlots() throws Exception {
        UUID measureId = UUID.randomUUID();
        when(offeredMeasureService.findMine(measureId)).thenReturn(Optional.of(
            new OfferedMeasureView(UUID.randomUUID(), UUID.randomUUID(), measureId, "Accoglienza",
                List.of(new WeeklySlotView(DayOfWeek.FRIDAY, LocalTime.of(14, 0), LocalTime.of(18, 30))))
        ));

        String content = mockMvc.perform(get("/opt/measures/" + measureId + "/edit"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();

        assertThat(daySection(content, "FRIDAY")).contains("checked").contains("value=\"14:00\"");
        assertThat(daySection(content, "MONDAY")).doesNotContain("checked");
    }

    /** Il testo dal blocco del giorno fino al blocco del giorno successivo nel form. */
    private static String daySection(String content, String day) {
        int start = content.indexOf("data-day=\"" + day + "\"");
        int end = content.indexOf("data-day=\"", start + 1);
        return content.substring(start, end < 0 ? content.length() : end);
    }

    @Test
    @WithMockUser(roles = "OPERATORE_OPT")
    void editFormLocksMeasureAndShowsItsNameEvenIfInactive() throws Exception {
        UUID measureId = UUID.randomUUID();
        when(offeredMeasureService.findMine(measureId)).thenReturn(Optional.of(
            new OfferedMeasureView(UUID.randomUUID(), UUID.randomUUID(), measureId, "Accoglienza",
                List.of(new WeeklySlotView(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(13, 0))))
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
                .param("slotRows[0].day", "MONDAY").param("slotRows[0].start", "08:00").param("slotRows[0].end", "13:00")
                .param("slotRows[1].day", "FRIDAY").param("slotRows[1].start", "14:00").param("slotRows[1].end", "18:00")
                .param("slotRows[2].day", "").param("slotRows[2].start", "").param("slotRows[2].end", ""))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/opt/measures"));

        ArgumentCaptor<DeclareOfferedMeasureCommand> captor = ArgumentCaptor.forClass(DeclareOfferedMeasureCommand.class);
        verify(offeredMeasureService).declareOfferedMeasure(captor.capture());
        DeclareOfferedMeasureCommand command = captor.getValue();
        assertThat(command.measureId()).isEqualTo(measureId);
        assertThat(command.slots()).containsExactly(
            new WeeklySlotDto(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(13, 0)),
            new WeeklySlotDto(DayOfWeek.FRIDAY, LocalTime.of(14, 0), LocalTime.of(18, 0)));
    }

    @Test
    @WithMockUser(roles = "OPERATORE_OPT")
    void invalidDayIsShownAsFormErrorAndNothingIsSaved() throws Exception {
        mockMvc.perform(post("/opt/measures").with(csrf())
                .param("measureId", UUID.randomUUID().toString())
                .param("slotRows[0].day", "FUNDAY").param("slotRows[0].start", "08:00").param("slotRows[0].end", "12:00"))
            .andExpect(status().isOk())
            .andExpect(view().name("providers/offered-measures-detail"))
            .andExpect(content().string(containsString("Giorno non valido")));

        verify(offeredMeasureService, never()).declareOfferedMeasure(any());
    }

    @Test
    @WithMockUser(roles = "OPERATORE_OPT")
    void domainRejectionIsShownAsFormErrorAndKeepsTheRows() throws Exception {
        UUID measureId = UUID.randomUUID();
        doThrow(new IllegalArgumentException("L'orario di fine deve essere successivo a quello di inizio"))
            .when(offeredMeasureService).declareOfferedMeasure(any());

        mockMvc.perform(post("/opt/measures").with(csrf())
                .param("measureId", measureId.toString())
                .param("slotRows[0].day", "MONDAY").param("slotRows[0].start", "13:00").param("slotRows[0].end", "08:00"))
            .andExpect(status().isOk())
            .andExpect(view().name("providers/offered-measures-detail"))
            .andExpect(content().string(containsString("successivo a quello di inizio")))
            .andExpect(content().string(containsString("value=\"13:00\"")));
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
