package picus.requests.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Richiesta di sostegno priva di dati identificativi dell'assistito (QS-03). */
@Entity
@Table(name = "service_requests")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ServiceRequest {
    @Id @GeneratedValue private UUID id;
    @Version private long version;
    @Column(nullable = false, updatable = false) private UUID organizationId;
    @Column(nullable = false, updatable = false) private UUID measureId;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private RecipientType recipientType;
    @Embedded private RequestNote note;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private RequestStatus status;
    @Column(nullable = false, updatable = false) private Instant createdAt;
    private Instant takenChargeAt;
    private Instant resolvedAt;
    private UUID proposedProviderId;
    @Column(length = 500) private String rejectionReason;

    public ServiceRequest(UUID organizationId, UUID measureId, RecipientType recipientType, String note) {
        this.organizationId = Objects.requireNonNull(organizationId, "Organizzazione obbligatoria");
        this.measureId = Objects.requireNonNull(measureId, "Misura obbligatoria");
        this.recipientType = Objects.requireNonNull(recipientType, "Destinatario obbligatorio");
        this.note = new RequestNote(note);
        this.status = RequestStatus.INVIATA;
        this.createdAt = Instant.now();
    }

    /** Presa in carico del Banco: Inviata -> In lavorazione. */
    public void takeCharge() {
        requireStatus(RequestStatus.INVIATA);
        status = RequestStatus.IN_LAVORAZIONE;
        takenChargeAt = Instant.now();
    }

    /** Una sola proposta aperta per volta (US-09). */
    public void proposeToProvider(UUID providerId) {
        requireStatus(RequestStatus.IN_LAVORAZIONE);
        Objects.requireNonNull(providerId, "Erogatore obbligatorio");
        if (proposedProviderId != null) {
            throw new IllegalStateException("Esiste già una proposta in attesa di risposta.");
        }
        proposedProviderId = providerId;
    }

    /** Un rifiuto intermedio libera la proposta senza cambiare lo stato. */
    public void recordProviderRefusal(UUID providerId) {
        requireProposal(providerId);
        proposedProviderId = null;
    }

    /** Il Banco registra l'accettazione del candidato attualmente proposto. */
    public void recordAcceptance(UUID providerId) {
        requireProposal(providerId);
        status = RequestStatus.ACCETTATA;
        resolvedAt = Instant.now();
    }

    /** Rifiuto finale del Banco, con motivazione sintetica visibile all'OPT. */
    public void reject(String reason) {
        requireStatus(RequestStatus.IN_LAVORAZIONE);
        if (reason == null || reason.isBlank() || reason.length() > 500) {
            throw new IllegalArgumentException("Inserire una motivazione da 1 a 500 caratteri.");
        }
        rejectionReason = new RequestNote(reason).getValue();
        proposedProviderId = null;
        status = RequestStatus.RIFIUTATA;
        resolvedAt = Instant.now();
    }

    private void requireProposal(UUID providerId) {
        requireStatus(RequestStatus.IN_LAVORAZIONE);
        if (providerId == null || !providerId.equals(proposedProviderId)) {
            throw new IllegalStateException("La risposta non corrisponde alla proposta corrente.");
        }
    }

    private void requireStatus(RequestStatus expected) {
        if (status != expected) {
            throw new IllegalStateException("Transizione non consentita dallo stato corrente.");
        }
    }
}
