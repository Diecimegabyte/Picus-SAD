package picus.providers.api;

import java.time.DayOfWeek;
import java.time.LocalTime;

/**
 * Vista di sola lettura di uno slot settimanale (giorno e intervallo orario).
 *
 * @param dayOfWeek giorno della settimana
 * @param startTime orario di inizio
 * @param endTime orario di fine
 */
public record WeeklySlotView(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) {
}
