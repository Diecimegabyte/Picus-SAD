package picus.shell.web;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

/** Date per le pagine: fuso Europe/Rome, formato dd/MM/yyyy HH:mm (e dd/MM/yyyy per le date). */
@Component("dates")
public class DateFormats {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("Europe/Rome"));
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public String format(Instant instant) { return instant == null ? "—" : FORMAT.format(instant); }

    public String formatDate(LocalDate date) { return date == null ? "—" : DATE_FORMAT.format(date); }
}
