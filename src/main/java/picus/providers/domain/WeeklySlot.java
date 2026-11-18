package picus.providers.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Slot settimanale: giorno della settimana e fascia oraria precisa (US-05, OQ-07).
 *
 * <p>Rappresenta una fascia di disponibilità regolare (es. Lunedì 08:00–17:00). La fine deve essere
 * successiva all'inizio; le fasce dello stesso giorno non devono sovrapporsi (vedi {@link #overlaps(WeeklySlot)}).
 */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WeeklySlot implements Comparable<WeeklySlot> {

    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 20)
    private DayOfWeek dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    /**
     * Costruisce uno slot settimanale validando campi obbligatori e ordine degli orari.
     *
     * @param dayOfWeek giorno della settimana
     * @param startTime orario di inizio
     * @param endTime orario di fine, strettamente successivo all'inizio
     */
    public WeeklySlot(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) {
        if (dayOfWeek == null) {
            throw new IllegalArgumentException("Il giorno della settimana è obbligatorio");
        }
        if (startTime == null || endTime == null) {
            throw new IllegalArgumentException("Orario di inizio e di fine sono obbligatori");
        }
        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("L'orario di fine deve essere successivo a quello di inizio");
        }
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    /**
     * Indica se due slot si sovrappongono nello stesso giorno. Fasce contigue (08:00–12:00 e 12:00–13:00)
     * non si sovrappongono; due slot identici sì.
     *
     * @param other altro slot
     * @return vero se giorno coincide e gli intervalli si intersecano
     */
    public boolean overlaps(WeeklySlot other) {
        return dayOfWeek == other.dayOfWeek
            && startTime.isBefore(other.endTime)
            && other.startTime.isBefore(endTime);
    }

    /** Ordine di visualizzazione: giorno (lunedì→domenica), poi orario di inizio. */
    @Override
    public int compareTo(WeeklySlot other) {
        int byDay = dayOfWeek.compareTo(other.dayOfWeek);
        return byDay != 0 ? byDay : startTime.compareTo(other.startTime);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof WeeklySlot that)) {
            return false;
        }
        return dayOfWeek == that.dayOfWeek && startTime.equals(that.startTime) && endTime.equals(that.endTime);
    }

    @Override
    public int hashCode() {
        return Objects.hash(dayOfWeek, startTime, endTime);
    }

    @Override
    public String toString() {
        return dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ITALIAN) + " " + startTime + "–" + endTime;
    }
}
