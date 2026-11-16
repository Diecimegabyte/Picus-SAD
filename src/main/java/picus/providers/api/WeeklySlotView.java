package picus.providers.api;

import java.time.DayOfWeek;

/**
 * Vista di sola lettura di uno slot settimanale (giorno e fascia oraria).
 *
 * @param dayOfWeek giorno della settimana
 * @param timeSlot nome della fascia oraria (es. MATTINA, POMERIGGIO)
 */
public record WeeklySlotView(DayOfWeek dayOfWeek, String timeSlot) {
}
