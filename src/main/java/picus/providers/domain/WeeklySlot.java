package picus.providers.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.DayOfWeek;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Slot settimanale che unisce giorno della settimana e fascia oraria (US-05, OQ-07).
 *
 * <p>Rappresenta una fascia di disponibilità regolare (es. Lunedì Mattina).
 */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WeeklySlot {

    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 20)
    private DayOfWeek dayOfWeek;

    @Enumerated(EnumType.STRING)
    @Column(name = "time_slot", nullable = false, length = 20)
    private TimeSlot timeSlot;

    /**
     * Costruisce uno slot settimanale validando che né giorno né fascia siano nulli.
     *
     * @param dayOfWeek giorno della settimana
     * @param timeSlot fascia oraria
     */
    public WeeklySlot(DayOfWeek dayOfWeek, TimeSlot timeSlot) {
        if (dayOfWeek == null) {
            throw new IllegalArgumentException("Il giorno della settimana è obbligatorio");
        }
        if (timeSlot == null) {
            throw new IllegalArgumentException("La fascia oraria è obbligatoria");
        }
        this.dayOfWeek = dayOfWeek;
        this.timeSlot = timeSlot;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof WeeklySlot that)) {
            return false;
        }
        return dayOfWeek == that.dayOfWeek && timeSlot == that.timeSlot;
    }

    @Override
    public int hashCode() {
        return Objects.hash(dayOfWeek, timeSlot);
    }

    @Override
    public String toString() {
        return dayOfWeek + " " + timeSlot;
    }
}
