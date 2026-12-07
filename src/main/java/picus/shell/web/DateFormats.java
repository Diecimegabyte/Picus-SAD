package picus.shell.web;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Date per le pagine: fuso Europe/Rome, formato dd/MM/yyyy HH:mm (e dd/MM/yyyy per le date). */
@Component("dates")
public class DateFormats {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("Europe/Rome"));
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ITALIAN);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.of("Europe/Rome"));

    public String format(Instant instant) { return instant == null ? "—" : FORMAT.format(instant); }

    public String formatDate(LocalDate date) { return date == null ? "—" : DATE_FORMAT.format(date); }

    /** Giorno per esteso, con l'iniziale maiuscola: «Lunedì 14 dicembre 2026». Titoli dell'agenda (US-39). */
    public String formatDay(LocalDate date) {
        if (date == null) {
            return "—";
        }
        String day = DAY_FORMAT.format(date);
        return Character.toUpperCase(day.charAt(0)) + day.substring(1);
    }

    /** Solo l'ora, in ora italiana: «09:30». */
    public String formatTime(Instant instant) { return instant == null ? "—" : TIME_FORMAT.format(instant); }
}
