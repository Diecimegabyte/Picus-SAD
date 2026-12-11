package picus.requests.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Notifica interna dell'appuntamento fissato dal Banco (US-42, criterio 6). Una per destinatario: l'OPT richiedente
 * e l'erogatore con account, che è un'OPT erogatrice oppure un operatore. Copia solo numero della pratica, data,
 * ora e modalità: luogo, referente e collegamento restano nel dettaglio, dove si controlla chi può leggerli.
 */
@Entity
@Table(name = "request_appointment_notifications", indexes = {
    @Index(name = "ix_appointment_notifications_org", columnList = "organization_id"),
    @Index(name = "ix_appointment_notifications_account", columnList = "account_id")})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AppointmentNotification {
    /** Chi riceve la notifica: decide il dettaglio a cui porta. */
    public enum Audience { RICHIEDENTE, EROGATORE }

    /** Tipo di evento notificato: appuntamento fissato (US-42) oppure svolto (US-41). */
    public enum Kind { FISSATO, SVOLTO }

    @Id private UUID id;
    @Column(nullable = false, updatable = false) private UUID requestId;
    @Column(updatable = false) private Long requestNumber;
    @Enumerated(EnumType.STRING) @Column(nullable = false, updatable = false, length = 20) private Audience audience;
    @Enumerated(EnumType.STRING) @Column(nullable = false, updatable = false, length = 20) private Kind kind = Kind.FISSATO;
    /** OPT destinataria; {@code null} se la notifica è per un operatore. */
    @Column(name = "organization_id", updatable = false) private UUID organizationId;
    /** Operatore destinatario; {@code null} se la notifica è per un'OPT. */
    @Column(name = "account_id", updatable = false) private UUID accountId;
    @Column(nullable = false, updatable = false) private Instant startsAt;
    @Enumerated(EnumType.STRING) @Column(nullable = false, updatable = false, length = 20) private AppointmentMode mode;
    @Column(nullable = false, updatable = false) private Instant createdAt;
    @ElementCollection
    @CollectionTable(name = "request_appointment_notification_seen", joinColumns = @JoinColumn(name = "notification_id"),
        uniqueConstraints = @UniqueConstraint(columnNames = {"notification_id", "user_id"}))
    @MapKeyColumn(name = "user_id")
    @Column(name = "seen_at", nullable = false)
    @Getter(AccessLevel.NONE)
    private Map<UUID, Instant> seenAtByUser = new HashMap<>();

    /** Per l'OPT che ha fatto la richiesta. */
    public static AppointmentNotification forRequester(ServiceRequest request, Instant now) {
        Appointment appointment = request.getAppointment()
            .orElseThrow(() -> new IllegalStateException("Solo un appuntamento fissato genera una notifica."));
        return create(request, Audience.RICHIEDENTE, request.getOrganizationId(), null, Kind.FISSATO, appointment, now);
    }

    /** Per l'erogatore che ha accettato: la sua OPT oppure il suo account di operatore, mai entrambi. */
    public static AppointmentNotification forProvider(ServiceRequest request, UUID organizationId, UUID accountId,
                                                      Instant now) {
        if ((organizationId == null) == (accountId == null)) {
            throw new IllegalArgumentException("Indicare l'OPT oppure l'account dell'erogatore.");
        }
        Appointment appointment = request.getAppointment()
            .orElseThrow(() -> new IllegalStateException("Solo un appuntamento fissato genera una notifica."));
        return create(request, Audience.EROGATORE, organizationId, accountId, Kind.FISSATO, appointment, now);
    }

    /** Per l'OPT richiedente quando l'appuntamento risulta svolto (US-41). */
    public static AppointmentNotification forCompleted(ServiceRequest request, Instant now) {
        Appointment appointment = request.getAppointment().filter(Appointment::isHeld)
            .orElseThrow(() -> new IllegalStateException("Solo un appuntamento svolto genera questa notifica."));
        return create(request, Audience.RICHIEDENTE, request.getOrganizationId(), null, Kind.SVOLTO, appointment, now);
    }

    private static AppointmentNotification create(ServiceRequest request, Audience audience, UUID organizationId,
                                                  UUID accountId, Kind kind, Appointment appointment, Instant now) {
        var notification = new AppointmentNotification();
        notification.id = UUID.randomUUID();
        notification.requestId = Objects.requireNonNull(request.getId(), "Pratica salvata obbligatoria");
        notification.requestNumber = request.getNumber();
        notification.audience = audience;
        notification.kind = Objects.requireNonNull(kind, "Tipo di notifica obbligatorio");
        notification.organizationId = organizationId;
        notification.accountId = accountId;
        notification.startsAt = appointment.getStartsAt();
        notification.mode = appointment.getMode();
        notification.createdAt = Objects.requireNonNull(now, "Data della notifica obbligatoria");
        return notification;
    }

    /** Stato personale di consultazione, come per gli esiti (US-14). */
    public boolean isUnseenBy(UUID userId) {
        return !seenAtByUser.containsKey(Objects.requireNonNull(userId, "Utente obbligatorio"));
    }

    public void markSeenBy(UUID userId) {
        seenAtByUser.putIfAbsent(Objects.requireNonNull(userId, "Utente obbligatorio"), Instant.now());
    }

    /** Quando l'utente l'ha vista: per l'export dei suoi dati (#175). */
    public Optional<Instant> seenAtBy(UUID userId) {
        return Optional.ofNullable(seenAtByUser.get(Objects.requireNonNull(userId, "Utente obbligatorio")));
    }

    /** Toglie la consultazione dell'utente, per l'anonimizzazione del suo account (#175). */
    public boolean clearSeenBy(UUID userId) {
        return seenAtByUser.remove(Objects.requireNonNull(userId, "Utente obbligatorio")) != null;
    }

    /** {@code true} se la notifica è indirizzata all'account (operatore erogatore), non a un'OPT. */
    public boolean isAddressedTo(UUID accountId) {
        return this.accountId != null && this.accountId.equals(accountId);
    }
}
