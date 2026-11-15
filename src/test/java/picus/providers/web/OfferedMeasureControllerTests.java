package picus.providers.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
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
    @WithMockUser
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
    @WithMockUser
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
    @WithMockUser
    void showEditFormReturnsPrepopulatedView() throws Exception {
        UUID measureId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        when(offeredMeasureService.myOfferedMeasures()).thenReturn(List.of(
            new OfferedMeasureView(UUID.randomUUID(), orgId, measureId, "Accoglienza", Set.of(new WeeklySlotView(DayOfWeek.FRIDAY, "POMERIGGIO")))
        ));

        mockMvc.perform(get("/opt/measures/" + measureId + "/edit"))
            .andExpect(status().isOk())
            .andExpect(view().name("providers/offered-measures-detail"))
            .andExpect(content().string(containsString("value=\"FRIDAY_POMERIGGIO\"")))
            .andExpect(content().string(containsString("checked=\"checked\"")));
    }

    @Test
    @WithMockUser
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
    @WithMockUser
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
