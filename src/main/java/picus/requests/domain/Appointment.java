package picus.requests.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Appuntamento di una richiesta accettata (US-36). Fa parte dell'aggregato {@link ServiceRequest}: si crea solo
 * da lì, nella stessa transazione e con la stessa versione ottimistica della richiesta. Una richiesta ne ha al più
 * uno; spostamento e annullamento (US-38) ed esito (US-41) aggiungeranno il proprio stato.
 */
@Entity
@Table(name = "request_appointments", indexes = {
    @Index(name = "ix_request_appointments_request", columnList = "request_id"),
    @Index(name = "ix_request_appointments_provider", columnList = "provider_id, starts_at")})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Appointment {
    @Id private UUID id;
    /** Erogatore della proposta accettata: chi svolge l'appuntamento. */
    @Column(name = "provider_id", nullable = false, updatable = false) private UUID providerId;
    @Column(name = "starts_at", nullable = false) private Instant startsAt;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private AppointmentMode mode;
    @Column(length = AppointmentDetails.PLACE_MAX) private String place;
    @Column(length = AppointmentDetails.CONTACT_MAX) private String contactPerson;
    @Column(length = AppointmentDetails.LINK_MAX) private String videoLink;
    @Column(nullable = false, updatable = false) private Instant createdAt;
    /** Utente che l'ha fissato: l'operatore del Banco (US-42); per le richieste accettate prima, l'erogatore. */
    @Column(nullable = false, updatable = false) private UUID createdBy;

    Appointment(UUID providerId, AppointmentDetails details, UUID createdBy, Instant createdAt) {
        this.id = UUID.randomUUID();
        this.providerId = Objects.requireNonNull(providerId, "Erogatore obbligatorio");
        this.startsAt = details.startsAt();
        this.mode = details.mode();
        this.place = details.place();
        this.contactPerson = details.contactPerson();
        this.videoLink = details.videoLink();
        this.createdBy = Objects.requireNonNull(createdBy, "Utente obbligatorio");
        this.createdAt = Objects.requireNonNull(createdAt, "Data di registrazione obbligatoria");
    }

    void update(AppointmentDetails details) {
        this.startsAt = details.startsAt();
        this.mode = details.mode();
        this.place = details.place();
        this.contactPerson = details.contactPerson();
        this.videoLink = details.videoLink();
    }
}
