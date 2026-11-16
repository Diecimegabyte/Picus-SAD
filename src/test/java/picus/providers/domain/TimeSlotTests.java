package picus.providers.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TimeSlotTests {

    @Test
    void enumHasExpectedValues() {
        assertThat(TimeSlot.values()).containsExactly(TimeSlot.MATTINA, TimeSlot.POMERIGGIO);
    }

    @Test
    void hasDescriptiveLabels() {
        assertThat(TimeSlot.MATTINA.getLabel()).contains("Mattina");
        assertThat(TimeSlot.POMERIGGIO.getLabel()).contains("Pomeriggio");
    }
}
