package picus.requests.web;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

/** Date per le pagine: fuso Europe/Rome, formato dd/MM/yyyy HH:mm. */
@Component("dates")
public class DateFormats {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("Europe/Rome"));

    public String format(Instant instant) { return instant == null ? "—" : FORMAT.format(instant); }
}
