package picus.providers.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DeclareOfferedMeasureFormTests {

    @Test
    void formatsTimeSlotCaseInsensitively() {
        assertThat(DeclareOfferedMeasureForm.formatTimeSlot("MATTINA")).isEqualTo("Mattina");
        assertThat(DeclareOfferedMeasureForm.formatTimeSlot("mattina")).isEqualTo("Mattina");
        assertThat(DeclareOfferedMeasureForm.formatTimeSlot("POMERIGGIO")).isEqualTo("Pomeriggio");
        assertThat(DeclareOfferedMeasureForm.formatTimeSlot("Pomeriggio")).isEqualTo("Pomeriggio");
    }

    @Test
    void returnsUnknownTimeSlotUnchanged() {
        assertThat(DeclareOfferedMeasureForm.formatTimeSlot("SERA")).isEqualTo("SERA");
        assertThat(DeclareOfferedMeasureForm.formatTimeSlot(null)).isNull();
    }
}
