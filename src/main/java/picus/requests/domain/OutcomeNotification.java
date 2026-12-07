package picus.requests.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OptimisticLock;

/** Esito interno per l'OPT richiedente; una notifica per pratica, nessun candidato o nota. */
@Entity
@Table(name = "request_outcome_notifications",
    indexes = @Index(name = "ix_outcome_notifications_org", columnList = "organization_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OutcomeNotification {
    @Id @Column(name = "request_id") private UUID requestId;
    @Column(updatable = false) private Long requestNumber;
    @Version private long version;
    @Column(nullable = false, updatable = false) private UUID organizationId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, updatable = false) private RequestStatus outcome;
    @Column(nullable = false, updatable = false) private Instant createdAt;
    @Column(length = 500, updatable = false) private String rejectionReason;
    @ElementCollection
    @CollectionTable(name = "request_outcome_seen", joinColumns = @JoinColumn(name = "request_id"),
        uniqueConstraints = @UniqueConstraint(columnNames = {"request_id", "user_id"}))
    @MapKeyColumn(name = "user_id")
    @Column(name = "seen_at", nullable = false)
    @Getter(AccessLevel.NONE)
    // shortcut: lo stesso utente da due schede in contemporanea viola il vincolo unico (errore 500), da gestire se diventa un caso reale.
    @OptimisticLock(excluded = true)
    private Map<UUID, Instant> seenAtByUser = new HashMap<>();

    /** Copia soltanto i dati dell'esito definitivo; la pratica resta proprietaria del proprio stato. */
    public static OutcomeNotification forRequest(ServiceRequest request) {
        if (request.getStatus() != RequestStatus.ACCETTATA && request.getStatus() != RequestStatus.RIFIUTATA) {
            throw new IllegalStateException("Solo un esito definitivo genera una notifica.");
        }
        var notification = new OutcomeNotification();
        notification.requestId = Objects.requireNonNull(request.getId(), "Pratica salvata obbligatoria");
        notification.requestNumber = request.getNumber();
        notification.organizationId = request.getOrganizationId();
        notification.outcome = request.getStatus();
        notification.createdAt = Objects.requireNonNull(request.getResolvedAt(), "Data dell'esito obbligatoria");
        notification.rejectionReason = request.getRejectionReason();
        return notification;
    }

    /** Stato personale di consultazione, non prova di lettura di una comunicazione (US-14). */
    public boolean isUnseenBy(UUID userId) {
        return !seenAtByUser.containsKey(Objects.requireNonNull(userId, "Utente obbligatorio"));
    }

    /** L'application passa l'UUID dell'utente autenticato, mai un destinatario scelto dal client. */
    public void markSeenBy(UUID userId) {
        seenAtByUser.putIfAbsent(Objects.requireNonNull(userId, "Utente obbligatorio"), Instant.now());
    }

    /** Restituisce l'istante di prima visualizzazione da parte dell'utente, se presente. */
    public java.util.Optional<Instant> seenAtBy(UUID userId) {
        return java.util.Optional.ofNullable(seenAtByUser.get(Objects.requireNonNull(userId, "Utente obbligatorio")));
    }

    /** Rimuove lo stato personale di visualizzazione dell'utente (art. 17 GDPR, #175). */
    public boolean clearSeenBy(UUID userId) {
        return seenAtByUser.remove(Objects.requireNonNull(userId, "Utente obbligatorio")) != null;
    }
}
