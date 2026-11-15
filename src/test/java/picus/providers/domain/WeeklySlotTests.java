package picus.providers.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.DayOfWeek;
import org.junit.jupiter.api.Test;

class WeeklySlotTests {

    @Test
    void createsValidSlot() {
        WeeklySlot slot = new WeeklySlot(DayOfWeek.MONDAY, TimeSlot.MATTINA);

        assertThat(slot.getDayOfWeek()).isEqualTo(DayOfWeek.MONDAY);
        assertThat(slot.getTimeSlot()).isEqualTo(TimeSlot.MATTINA);
    }

    @Test
    void rejectsNullDayOfWeek() {
        assertThatThrownBy(() -> new WeeklySlot(null, TimeSlot.MATTINA))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("giorno della settimana");
    }

    @Test
    void rejectsNullTimeSlot() {
        assertThatThrownBy(() -> new WeeklySlot(DayOfWeek.MONDAY, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("fascia oraria");
    }

    @Test
    void valueEquality() {
        WeeklySlot slot1 = new WeeklySlot(DayOfWeek.FRIDAY, TimeSlot.POMERIGGIO);
        WeeklySlot slot2 = new WeeklySlot(DayOfWeek.FRIDAY, TimeSlot.POMERIGGIO);
        WeeklySlot slot3 = new WeeklySlot(DayOfWeek.SATURDAY, TimeSlot.POMERIGGIO);

        assertThat(slot1).isEqualTo(slot2).hasSameHashCodeAs(slot2);
        assertThat(slot1).isNotEqualTo(slot3);
    }
}
