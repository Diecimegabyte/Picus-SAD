package picus.requests.application;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import picus.requests.domain.AppointmentDetails;
import picus.requests.domain.AppointmentMode;

/** Appuntamenti dei dati demo (US-36): solo luoghi e referenti di servizio, mai dati di una persona assistita. */
final class DemoAppointments {
    private static final ZoneId ROME = ZoneId.of("Europe/Rome");

    /**
     * Appuntamento demo e istante in cui risulta fissato.
     *
     * @param details {@code null} per una pratica accettata ancora senza appuntamento
     */
    record Demo(AppointmentDetails details, Instant now) { }

    private DemoAppointments() {
    }

    /** In presenza fra {@code days} giorni all'ora indicata. */
    static AppointmentDetails inPerson(int days, int hour) {
        return new AppointmentDetails(at(days, hour), AppointmentMode.IN_PRESENZA,
            "Sede dell'erogatore, piano terra, sportello accoglienza", "Operatore dello sportello accoglienza", null);
    }

    /** A distanza fra {@code days} giorni all'ora indicata. */
    static AppointmentDetails remote(int days, int hour) {
        return new AppointmentDetails(at(days, hour), AppointmentMode.A_DISTANZA, null, null,
            "https://meet.example.org/picus-demo-" + Math.abs(days) + "-" + hour);
    }

    /** Ciclo di cinque casi: futuro in presenza, futuro a distanza, passato in presenza, passato a distanza, da fissare. */
    static Demo forIndex(int index) {
        int day = 1 + index % 12;
        int hour = 9 + index % 8;
        Instant now = Instant.now();
        return switch (index % 5) {
            case 0 -> new Demo(inPerson(day, hour), now);
            case 1 -> new Demo(remote(day, hour), now);
            case 2 -> new Demo(inPerson(-day, hour), now.minus(day + 2L, ChronoUnit.DAYS));
            case 3 -> new Demo(remote(-day, hour), now.minus(day + 2L, ChronoUnit.DAYS));
            default -> new Demo(null, now);
        };
    }

    private static Instant at(int days, int hour) {
        return LocalDate.now(ROME).plusDays(days).atTime(LocalTime.of(hour, 0)).atZone(ROME).toInstant();
    }
}
