package picus.providers.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OfferedMeasureTests {

    private static final UUID ORG_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MEASURE_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final WeeklySlot SLOT_MON_AM = new WeeklySlot(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(13, 0));
    private static final WeeklySlot SLOT_WED_PM = new WeeklySlot(DayOfWeek.WEDNESDAY, LocalTime.of(14, 0), LocalTime.of(18, 0));

    @Test
    void createsValidOfferedMeasure() {
        OfferedMeasure offered = new OfferedMeasure(ORG_ID, MEASURE_ID, List.of(SLOT_MON_AM, SLOT_WED_PM));

        assertThat(offered.getOrganizationId()).isEqualTo(ORG_ID);
        assertThat(offered.getMeasureId()).isEqualTo(MEASURE_ID);
        assertThat(offered.getAvailabilitySlots()).containsExactly(SLOT_MON_AM, SLOT_WED_PM);
    }

    @Test
    void rejectsNullOrganizationId() {
        assertThatThrownBy(() -> new OfferedMeasure(null, MEASURE_ID, List.of(SLOT_MON_AM)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("organizzazione");
    }

    @Test
    void rejectsNullMeasureId() {
        assertThatThrownBy(() -> new OfferedMeasure(ORG_ID, null, List.of(SLOT_MON_AM)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("misura");
    }

    @Test
    void rejectsZeroSlots() {
        assertThatThrownBy(() -> new OfferedMeasure(ORG_ID, MEASURE_ID, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("capacità di erogazione");

        assertThatThrownBy(() -> new OfferedMeasure(ORG_ID, MEASURE_ID, List.of()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("capacità di erogazione");
    }

    @Test
    void allowsSeveralSlotsOnTheSameDayWhenTouching() {
        WeeklySlot morning = new WeeklySlot(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(12, 0));
        WeeklySlot afternoon = new WeeklySlot(DayOfWeek.MONDAY, LocalTime.of(12, 0), LocalTime.of(13, 0));

        OfferedMeasure offered = new OfferedMeasure(ORG_ID, MEASURE_ID, List.of(afternoon, morning));

        assertThat(offered.getAvailabilitySlots()).containsExactly(morning, afternoon);
    }

    @Test
    void rejectsOverlappingSlotsOnTheSameDay() {
        WeeklySlot morning = new WeeklySlot(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(12, 0));
        WeeklySlot overlapping = new WeeklySlot(DayOfWeek.MONDAY, LocalTime.of(11, 0), LocalTime.of(13, 0));

        assertThatThrownBy(() -> new OfferedMeasure(ORG_ID, MEASURE_ID, List.of(morning, overlapping)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("sovrapposte");
    }

    @Test
    void rejectsExactDuplicateSlots() {
        WeeklySlot first = new WeeklySlot(DayOfWeek.FRIDAY, LocalTime.of(8, 0), LocalTime.of(12, 0));
        WeeklySlot duplicate = new WeeklySlot(DayOfWeek.FRIDAY, LocalTime.of(8, 0), LocalTime.of(12, 0));

        assertThatThrownBy(() -> new OfferedMeasure(ORG_ID, MEASURE_ID, List.of(first, duplicate)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("sovrapposte");
    }

    @Test
    void updatesSlotsSuccessfully() {
        OfferedMeasure offered = new OfferedMeasure(ORG_ID, MEASURE_ID, List.of(SLOT_MON_AM));
        WeeklySlot newSlot = new WeeklySlot(DayOfWeek.FRIDAY, LocalTime.of(9, 0), LocalTime.of(10, 0));

        offered.updateSlots(List.of(newSlot));

        assertThat(offered.getAvailabilitySlots()).containsExactly(newSlot);
    }

    @Test
    void updateSlotsRejectsZeroSlotsAndOverlapsKeepingOldSlots() {
        OfferedMeasure offered = new OfferedMeasure(ORG_ID, MEASURE_ID, List.of(SLOT_MON_AM));

        assertThatThrownBy(() -> offered.updateSlots(null))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> offered.updateSlots(List.of()))
            .isInstanceOf(IllegalArgumentException.class);

        WeeklySlot a = new WeeklySlot(DayOfWeek.SATURDAY, LocalTime.of(8, 0), LocalTime.of(10, 0));
        WeeklySlot b = new WeeklySlot(DayOfWeek.SATURDAY, LocalTime.of(9, 0), LocalTime.of(11, 0));
        assertThatThrownBy(() -> offered.updateSlots(List.of(a, b)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("sovrapposte");
        assertThat(offered.getAvailabilitySlots()).containsExactly(SLOT_MON_AM);
    }
}
