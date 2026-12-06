package picus.providers.api;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * Vista di sola lettura di uno slot settimanale (giorno e intervallo orario).
 *
 * @param dayOfWeek giorno della settimana
 * @param startTime orario di inizio
 * @param endTime orario di fine
 */
public record WeeklySlotView(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) {

    /** Forma breve per le tabelle, es. «lun 08:00–12:00». */
    public String label() {
        return dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ITALIAN) + " " + startTime + "–" + endTime;
    }
}
