package picus.requests.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Appuntamento di servizio: nessun recapito o domicilio dell'assistito. */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Appointment {
    @Column(name = "appointment_at") private Instant scheduledAt;
    @Column(name = "appointment_location", length = 200) private String location;

    public Appointment(Instant scheduledAt, String location) {
        if (scheduledAt == null || !scheduledAt.isAfter(Instant.now())) {
            throw new IllegalArgumentException("Indicare data e ora future per l'appuntamento.");
        }
        if (location == null || location.isBlank() || location.trim().length() > 200) {
            throw new IllegalArgumentException("Indicare il luogo o la modalità a distanza (massimo 200 caratteri).");
        }
        this.scheduledAt = scheduledAt;
        this.location = location.trim();
    }
}
