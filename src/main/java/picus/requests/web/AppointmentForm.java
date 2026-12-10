package picus.requests.web;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import org.springframework.validation.Errors;
import picus.requests.domain.AppointmentDetails;
import picus.requests.domain.AppointmentMode;
import picus.requests.domain.InvalidAppointmentException;
import java.time.format.DateTimeFormatter;

/**
 * Campi dell'appuntamento come arrivano dalla pagina (US-36). Sono testo: un valore illeggibile diventa un errore
 * accanto al campo, non una pagina d'errore. Data e ora sono in ora italiana.
 */
public record AppointmentForm(String date, String time, String mode, String place, String contactPerson,
                              String videoLink) {
    static final ZoneId ROME = ZoneId.of("Europe/Rome");

    static AppointmentForm empty() {
        return new AppointmentForm("", "", "", "", "", "");
    }

    static AppointmentForm from(AppointmentDetails details) {
        java.time.ZonedDateTime when = details.startsAt().atZone(ROME);
        return new AppointmentForm(DateTimeFormatter.ISO_LOCAL_DATE.format(when),
            DateTimeFormatter.ofPattern("HH:mm").format(when), details.mode().name(),
            details.place(), details.contactPerson(), details.videoLink());
    }

    /**
     * Controlla i campi e, se sono tutti leggibili, costruisce l'appuntamento. Gli errori di forma (data, ora,
     * modalità, campi obbligatori) si segnalano tutti insieme; le regole del dominio una alla volta.
     *
     * @return l'appuntamento, oppure {@code null} se {@code errors} contiene almeno un errore
     */
    AppointmentDetails toDetails(Errors errors) {
        LocalDate day = parse(date, "date", "Indicare la data dell'appuntamento.", errors, LocalDate::parse);
        LocalTime hour = parse(time, "time", "Indicare l'ora dell'appuntamento.", errors, LocalTime::parse);
        AppointmentMode chosen = modeOrNull();
        if (chosen == null) {
            errors.rejectValue("mode", "appointment.mode", "Scegliere se l'appuntamento è in presenza o a distanza.");
        } else if (chosen == AppointmentMode.IN_PRESENZA) {
            required(place, "place", "Indicare il luogo dell'appuntamento.", errors);
            required(contactPerson, "contactPerson", "Indicare il referente e un recapito.", errors);
        } else {
            required(videoLink, "videoLink", "Indicare il collegamento alla videochiamata.", errors);
        }
        if (day != null && hour != null && ROME.getRules().getValidOffsets(day.atTime(hour)).isEmpty()) {
            // Il passaggio all'ora legale salta un'ora: atZone la sposterebbe senza dirlo a nessuno.
            errors.rejectValue("time", "appointment.time",
                "Questo orario non esiste per il passaggio all'ora legale: scegline un altro.");
        }
        if (errors.hasErrors()) {
            return null;
        }
        try {
            return new AppointmentDetails(day.atTime(hour).atZone(ROME).toInstant(), chosen, place, contactPerson, videoLink);
        } catch (InvalidAppointmentException e) {
            reject(e, errors);
            return null;
        }
    }

    /** Errore del dominio accanto al campo che lo ha causato. */
    static void reject(InvalidAppointmentException e, Errors errors) {
        errors.rejectValue(e.getField(), "appointment.invalid", e.getMessage());
    }

    private AppointmentMode modeOrNull() {
        try {
            return mode == null || mode.isBlank() ? null : AppointmentMode.valueOf(mode);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private interface Parser<T> {
        T parse(String value);
    }

    private static <T> T parse(String value, String field, String missing, Errors errors, Parser<T> parser) {
        if (value == null || value.isBlank()) {
            errors.rejectValue(field, "appointment.missing", missing);
            return null;
        }
        try {
            return parser.parse(value.trim());
        } catch (DateTimeParseException e) {
            errors.rejectValue(field, "appointment.format", "Valore non valido: usare il selettore della pagina.");
            return null;
        }
    }

    private static void required(String value, String field, String message, Errors errors) {
        if (value == null || value.isBlank()) {
            errors.rejectValue(field, "appointment.missing", message);
        }
    }
}
