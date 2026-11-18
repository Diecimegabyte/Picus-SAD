package picus.providers.application;

import java.time.DayOfWeek;
import java.time.LocalTime;

/**
 * DTO per la trasmissione di una fascia oraria settimanale nel livello application.
 *
 * @param dayOfWeek giorno della settimana
 * @param startTime orario di inizio
 * @param endTime orario di fine
 */
public record WeeklySlotDto(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) {
}
