package picus.providers.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.DayOfWeek;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OfferedMeasureTests {

    private static final UUID ORG_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MEASURE_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final WeeklySlot SLOT_MON_AM = new WeeklySlot(DayOfWeek.MONDAY, TimeSlot.MATTINA);
    private static final WeeklySlot SLOT_WED_PM = new WeeklySlot(DayOfWeek.WEDNESDAY, TimeSlot.POMERIGGIO);

    @Test
    void createsValidOfferedMeasure() {
        OfferedMeasure offered = new OfferedMeasure(ORG_ID, MEASURE_ID, Set.of(SLOT_MON_AM, SLOT_WED_PM));

        assertThat(offered.getOrganizationId()).isEqualTo(ORG_ID);
        assertThat(offered.getMeasureId()).isEqualTo(MEASURE_ID);
        assertThat(offered.getAvailabilitySlots()).containsExactlyInAnyOrder(SLOT_MON_AM, SLOT_WED_PM);
    }

    @Test
    void rejectsNullOrganizationId() {
        assertThatThrownBy(() -> new OfferedMeasure(null, MEASURE_ID, Set.of(SLOT_MON_AM)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("organizzazione");
    }

    @Test
    void rejectsNullMeasureId() {
        assertThatThrownBy(() -> new OfferedMeasure(ORG_ID, null, Set.of(SLOT_MON_AM)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("misura");
    }

    @Test
    void rejectsNullOrEmptySlots() {
        assertThatThrownBy(() -> new OfferedMeasure(ORG_ID, MEASURE_ID, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("capacità di erogazione");

        assertThatThrownBy(() -> new OfferedMeasure(ORG_ID, MEASURE_ID, Collections.emptySet()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("capacità di erogazione");
    }

    @Test
    void updatesSlotsSuccessfully() {
        OfferedMeasure offered = new OfferedMeasure(ORG_ID, MEASURE_ID, Set.of(SLOT_MON_AM));
        WeeklySlot newSlot = new WeeklySlot(DayOfWeek.FRIDAY, TimeSlot.MATTINA);

        offered.updateSlots(Set.of(newSlot));

        assertThat(offered.getAvailabilitySlots()).containsExactly(newSlot);
    }

    @Test
    void updateSlotsRejectsEmptyOrNull() {
        OfferedMeasure offered = new OfferedMeasure(ORG_ID, MEASURE_ID, Set.of(SLOT_MON_AM));

        assertThatThrownBy(() -> offered.updateSlots(null))
            .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> offered.updateSlots(Collections.emptySet()))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
