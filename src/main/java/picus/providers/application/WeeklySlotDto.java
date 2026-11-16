package picus.providers.application;

import java.time.DayOfWeek;

/**
 * DTO per la trasmissione di una fascia oraria settimanale nel livello application.
 *
 * @param dayOfWeek giorno della settimana
 * @param timeSlot nome della fascia oraria (MATTINA o POMERIGGIO)
 */
public record WeeklySlotDto(DayOfWeek dayOfWeek, String timeSlot) {
}
