package picus.providers.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class WeeklySlotTests {

    private static final LocalTime H8 = LocalTime.of(8, 0);
    private static final LocalTime H12 = LocalTime.of(12, 0);
    private static final LocalTime H13 = LocalTime.of(13, 0);
    private static final LocalTime H17 = LocalTime.of(17, 0);

    @Test
    void createsValidSlot() {
        WeeklySlot slot = new WeeklySlot(DayOfWeek.MONDAY, H8, H17);

        assertThat(slot.getDayOfWeek()).isEqualTo(DayOfWeek.MONDAY);
        assertThat(slot.getStartTime()).isEqualTo(H8);
        assertThat(slot.getEndTime()).isEqualTo(H17);
    }

    @Test
    void rejectsNullDayOfWeek() {
        assertThatThrownBy(() -> new WeeklySlot(null, H8, H17))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("giorno della settimana");
    }

    @Test
    void rejectsMissingTimes() {
        assertThatThrownBy(() -> new WeeklySlot(DayOfWeek.MONDAY, null, H17))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("obbligatori");
        assertThatThrownBy(() -> new WeeklySlot(DayOfWeek.MONDAY, H8, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("obbligatori");
    }

    @Test
    void rejectsEndNotAfterStart() {
        assertThatThrownBy(() -> new WeeklySlot(DayOfWeek.MONDAY, H13, H8))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("successivo");
        assertThatThrownBy(() -> new WeeklySlot(DayOfWeek.MONDAY, H8, H8))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("successivo");
    }

    @Test
    void touchingSlotsDoNotOverlap() {
        WeeklySlot morning = new WeeklySlot(DayOfWeek.MONDAY, H8, H12);
        WeeklySlot afternoon = new WeeklySlot(DayOfWeek.MONDAY, H12, H13);

        assertThat(morning.overlaps(afternoon)).isFalse();
        assertThat(afternoon.overlaps(morning)).isFalse();
    }

    @Test
    void partialAndIdenticalSlotsOverlap() {
        WeeklySlot morning = new WeeklySlot(DayOfWeek.MONDAY, H8, H12);

        assertThat(morning.overlaps(new WeeklySlot(DayOfWeek.MONDAY, LocalTime.of(11, 0), H13))).isTrue();
        assertThat(morning.overlaps(new WeeklySlot(DayOfWeek.MONDAY, H8, H12))).isTrue();
        assertThat(morning.overlaps(new WeeklySlot(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0)))).isTrue();
    }

    @Test
    void sameTimesOnDifferentDaysDoNotOverlap() {
        WeeklySlot monday = new WeeklySlot(DayOfWeek.MONDAY, H8, H12);
        WeeklySlot tuesday = new WeeklySlot(DayOfWeek.TUESDAY, H8, H12);

        assertThat(monday.overlaps(tuesday)).isFalse();
    }

    @Test
    void valueEquality() {
        WeeklySlot slot1 = new WeeklySlot(DayOfWeek.FRIDAY, H12, H17);
        WeeklySlot slot2 = new WeeklySlot(DayOfWeek.FRIDAY, H12, H17);
        WeeklySlot slot3 = new WeeklySlot(DayOfWeek.SATURDAY, H12, H17);
        WeeklySlot slot4 = new WeeklySlot(DayOfWeek.FRIDAY, H12, H13);

        assertThat(slot1).isEqualTo(slot2).hasSameHashCodeAs(slot2);
        assertThat(slot1).isNotEqualTo(slot3).isNotEqualTo(slot4);
    }

    @Test
    void ordersByDayThenStartTime() {
        WeeklySlot wedAfternoon = new WeeklySlot(DayOfWeek.WEDNESDAY, LocalTime.of(14, 0), H17);
        WeeklySlot monEvening = new WeeklySlot(DayOfWeek.MONDAY, LocalTime.of(14, 0), H17);
        WeeklySlot monMorning = new WeeklySlot(DayOfWeek.MONDAY, H8, H12);
        WeeklySlot sunday = new WeeklySlot(DayOfWeek.SUNDAY, H8, H12);

        assertThat(Stream.of(sunday, wedAfternoon, monEvening, monMorning).sorted())
            .containsExactly(monMorning, monEvening, wedAfternoon, sunday);
    }
}
