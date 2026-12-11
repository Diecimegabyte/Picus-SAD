package picus.requests.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Appuntamento di una richiesta accettata (US-36). Fa parte dell'aggregato {@link ServiceRequest}: si crea solo
 * da lì, nella stessa transazione e con la stessa versione ottimistica della richiesta. Quando un appuntamento è
 * segnato {@link AppointmentOutcome#NON_SVOLTO} (US-41), resta nello storico della richiesta e il Banco può
 * fissarne uno nuovo (US-42).
 */
@Entity
@Table(name = "request_appointments", indexes = {
    @Index(name = "ix_request_appointments_request", columnList = "request_id"),
    @Index(name = "ix_request_appointments_provider", columnList = "provider_id, starts_at")})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Appointment {
    @Id private UUID id;
    @Version private long version;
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
    @Enumerated(EnumType.STRING) @Column(length = 20) private AppointmentOutcome outcome;
    @Enumerated(EnumType.STRING) @Column(name = "not_held_reason", length = 40) private AppointmentNotHeldReason notHeldReason;
    @Column(name = "other_reason_detail", length = AppointmentOutcomeDetails.OTHER_REASON_MAX) private String otherReasonDetail;
    @Column(name = "outcome_recorded_at") private Instant outcomeRecordedAt;
    @Column(name = "outcome_recorded_by") private UUID outcomeRecordedBy;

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

    public boolean hasOutcome() { return outcome != null; }

    public boolean isHeld() { return outcome == AppointmentOutcome.SVOLTO; }

    public boolean isNotHeld() { return outcome == AppointmentOutcome.NON_SVOLTO; }

    public boolean isAwaitingOutcomeAt(Instant now) { return outcome == null && startsAt.isBefore(now); }

    /** Registra l'esito dell'appuntamento una volta sola, solo dopo il suo orario (US-41). */
    void recordOutcome(AppointmentOutcomeDetails details, UUID recordedBy, Instant now) {
        Objects.requireNonNull(details, "Esito obbligatorio");
        Objects.requireNonNull(recordedBy, "Utente obbligatorio");
        Objects.requireNonNull(now, "Data di registrazione obbligatoria");
        if (this.outcome != null) {
            throw new InvalidTransitionException("L'esito di questo appuntamento è già stato registrato.");
        }
        if (!this.startsAt.isBefore(now)) {
            throw new InvalidTransitionException("L'esito si può registrare solo dopo l'orario dell'appuntamento.");
        }
        this.outcome = details.outcome();
        this.notHeldReason = details.notHeldReason();
        this.otherReasonDetail = details.otherReasonDetail();
        this.outcomeRecordedAt = now;
        this.outcomeRecordedBy = recordedBy;
    }
}
