package picus.requests.application;

import java.time.Instant;
import picus.requests.domain.Appointment;
import picus.requests.domain.AppointmentMode;

/** Appuntamento per le pagine: in presenza luogo e referente, a distanza il collegamento (l'altro campo è vuoto). */
public record AppointmentView(Instant startsAt, AppointmentMode mode, String place, String contactPerson,
                              String videoLink) {

    static AppointmentView of(Appointment appointment) {
        return new AppointmentView(appointment.getStartsAt(), appointment.getMode(), appointment.getPlace(),
            appointment.getContactPerson(), appointment.getVideoLink());
    }
}
