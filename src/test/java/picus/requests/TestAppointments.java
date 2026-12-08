package picus.requests;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import picus.requests.domain.AppointmentDetails;
import picus.requests.domain.AppointmentMode;

/** Appuntamenti validi per i test (US-36): li richiedono il Banco che fissa e l'accettazione del Centro PICUS (US-42). L'erogatore accetta senza: se li invia, il server li ignora. */
public final class TestAppointments {
    private TestAppointments() {
    }

    /** In presenza, fra sette giorni. */
    public static AppointmentDetails valid() {
        return new AppointmentDetails(Instant.now().plus(7, ChronoUnit.DAYS), AppointmentMode.IN_PRESENZA,
            "Sede dell'erogatore, sportello accoglienza", "Operatore dello sportello", null);
    }

    /** Parametri del modulo per un appuntamento in presenza fra sette giorni alle 10:30. */
    public static RequestPostProcessor params() {
        String day = LocalDate.now(ZoneId.of("Europe/Rome")).plusDays(7).toString();
        return request -> {
            request.addParameter("date", day);
            request.addParameter("time", "10:30");
            request.addParameter("mode", "IN_PRESENZA");
            request.addParameter("place", "Sede dell'erogatore, sportello accoglienza");
            request.addParameter("contactPerson", "Operatore dello sportello");
            return request;
        };
    }
}
