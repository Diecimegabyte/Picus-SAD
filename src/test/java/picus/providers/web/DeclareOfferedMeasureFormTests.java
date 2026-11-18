package picus.providers.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import picus.providers.application.WeeklySlotDto;

class DeclareOfferedMeasureFormTests {

    private static DeclareOfferedMeasureForm.SlotRow row(String day, String start, String end) {
        DeclareOfferedMeasureForm.SlotRow row = new DeclareOfferedMeasureForm.SlotRow();
        row.setDay(day);
        row.setStart(start);
        row.setEnd(end);
        return row;
    }

    @Test
    void formatsSlotAsDayAndTimeRange() {
        assertThat(DeclareOfferedMeasureForm.formatSlot(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(17, 0)))
            .isEqualTo("Lunedì 08:00–17:00");
        assertThat(DeclareOfferedMeasureForm.formatSlot(DayOfWeek.SUNDAY, LocalTime.of(9, 30), LocalTime.of(12, 15)))
            .isEqualTo("Domenica 09:30–12:15");
    }

    @Test
    void convertsFilledRowsAndIgnoresBlankOnes() {
        var form = new DeclareOfferedMeasureForm(null, List.of(
            row("FRIDAY", "14:00", "18:30"),
            row("", "", ""),
            row(null, null, null)));

        assertThat(form.toSlots()).containsExactly(
            new WeeklySlotDto(DayOfWeek.FRIDAY, LocalTime.of(14, 0), LocalTime.of(18, 30)));
    }

    @Test
    void keepsIncompleteRowsSoTheDomainRejectsThem() {
        var form = new DeclareOfferedMeasureForm(null, List.of(row("MONDAY", "08:00", "")));

        assertThat(form.toSlots()).containsExactly(new WeeklySlotDto(DayOfWeek.MONDAY, LocalTime.of(8, 0), null));
    }

    @Test
    void invalidDayIsRejectedWithItalianMessage() {
        var form = new DeclareOfferedMeasureForm(null, List.of(row("FUNDAY", "08:00", "12:00")));

        assertThatThrownBy(form::toSlots)
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Giorno non valido");
    }

    @Test
    void invalidTimeIsRejectedWithItalianMessage() {
        for (String bad : List.of("25:00", "8.00", "08:00:30", "pomeriggio")) {
            var form = new DeclareOfferedMeasureForm(null, List.of(row("MONDAY", bad, "12:00")));
            assertThatThrownBy(form::toSlots)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Orario non valido: usare il formato HH:mm");
        }
    }

    @Test
    void rowsFromDomainValuesAreBoundBackToTheSameSlot() {
        var rowFromDomain = new DeclareOfferedMeasureForm.SlotRow(DayOfWeek.TUESDAY, LocalTime.of(14, 0), LocalTime.of(18, 0));

        assertThat(rowFromDomain.getDay()).isEqualTo("TUESDAY");
        assertThat(rowFromDomain.getStart()).isEqualTo("14:00");
        assertThat(rowFromDomain.getEnd()).isEqualTo("18:00");
    }

    @Test
    void formIsCreatedWithBlankRowsAfterExistingOnes() {
        var form = new DeclareOfferedMeasureForm(null, List.of(row("MONDAY", "08:00", "12:00")));

        assertThat(form.getSlotRows()).hasSize(1 + DeclareOfferedMeasureForm.BLANK_ROWS);
    }
}
