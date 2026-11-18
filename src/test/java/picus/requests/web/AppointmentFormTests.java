package picus.requests.web;

import static org.assertj.core.api.Assertions.*;
import java.time.LocalDateTime;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AppointmentFormTests {
    @ParameterizedTest @ValueSource(strings = {"2026-03-29T02:30", "2026-10-25T02:30"})
    void daylightSavingGapsAndOverlapsCannotSilentlyChangeTheChosenTime(String localTime) {
        var form = new AppointmentForm();
        form.setAppointmentAt(LocalDateTime.parse(localTime));
        form.setAppointmentLocation("Sede del servizio");
        assertThatThrownBy(form::toAppointment).isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("univoco");
    }
}
