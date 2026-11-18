package picus.requests.web;

import java.time.LocalDateTime;
import java.time.ZoneId;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;
import picus.requests.domain.Appointment;

/** Data e ora locali della sede del servizio; persistenza come istante UTC. */
@Getter
@Setter
public class AppointmentForm {
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime appointmentAt;
    private String appointmentLocation;

    Appointment toAppointment() {
        if (appointmentAt == null && (appointmentLocation == null || appointmentLocation.isBlank())) {
            return null;
        }
        ZoneId zone = ZoneId.of("Europe/Rome");
        if (appointmentAt != null && zone.getRules().getValidOffsets(appointmentAt).size() != 1) {
            throw new IllegalArgumentException("L'orario scelto non è univoco nel fuso Europe/Rome. Scegliere un altro orario.");
        }
        return new Appointment(appointmentAt == null ? null : appointmentAt.atZone(zone).toInstant(), appointmentLocation);
    }
}
