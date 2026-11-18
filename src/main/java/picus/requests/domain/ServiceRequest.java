package picus.requests.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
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
    private UUID pendingProposalId;
    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "request_id", nullable = false)
    @OrderColumn(name = "proposal_order")
    private List<RequestProposal> proposals = new ArrayList<>();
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

    /** Una sola proposta aperta per volta (US-09); restituisce l'UUID del tentativo. */
    public UUID proposeToProvider(UUID providerId) {
        return proposeToProvider(providerId, null);
    }

    public UUID proposeToProvider(UUID providerId, Appointment appointment) {
        requireStatus(RequestStatus.IN_LAVORAZIONE);
        if (pendingProposalId != null) {
            throw new InvalidTransitionException("Esiste già una proposta in attesa di risposta.");
        }
        RequestProposal proposal = new RequestProposal(providerId, appointment);
        proposals.add(proposal);
        pendingProposalId = proposal.getId();
        return pendingProposalId;
    }

    /** Il rifiuto conserva il tentativo nello storico e non chiude la richiesta. */
    public void recordProviderRefusal(UUID proposalId) {
        requirePendingProposal(proposalId).refuse();
        pendingProposalId = null;
    }

    /** Il Banco registra l'accettazione della singola proposta corrente. */
    public void recordAcceptance(UUID proposalId) {
        requirePendingProposal(proposalId).accept();
        pendingProposalId = null;
        status = RequestStatus.ACCETTATA;
        resolvedAt = Instant.now();
    }

    /** Risposta diretta dell'operatore con appuntamento confermato. */
    public void acceptByOperator(UUID proposalId, Appointment appointment) {
        requirePendingProposal(proposalId).acceptWithAppointment(appointment);
        pendingProposalId = null;
        status = RequestStatus.ACCETTATA;
        resolvedAt = Instant.now();
    }

    public Appointment acceptedAppointment() {
        return proposals.stream().filter(p -> p.getStatus() == ProposalStatus.ACCEPTED)
            .map(RequestProposal::getAppointment).filter(Objects::nonNull).findFirst().orElse(null);
    }

    /** Storico ordinato non modificabile dall'esterno dell'aggregato. */
    public List<RequestProposal> getProposals() {
        return List.copyOf(proposals);
    }

    /** Rifiuto finale del Banco: la motivazione sintetica è facoltativa (OQ-11); se presente è visibile all'OPT. */
    public void reject(String reason) {
        requireStatus(RequestStatus.IN_LAVORAZIONE);
        if (reason != null && reason.length() > 500) {
            throw new IllegalArgumentException("La motivazione può avere al massimo 500 caratteri.");
        }
        rejectionReason = reason == null || reason.isBlank() ? null : new RequestNote(reason).getValue();
        if (pendingProposalId != null) {
            requirePendingProposal(pendingProposalId).cancel();
            pendingProposalId = null;
        }
        status = RequestStatus.RIFIUTATA;
        resolvedAt = Instant.now();
    }

    private RequestProposal requirePendingProposal(UUID proposalId) {
        requireStatus(RequestStatus.IN_LAVORAZIONE);
        if (proposalId == null || !proposalId.equals(pendingProposalId)) {
            throw new InvalidTransitionException("La risposta non corrisponde alla proposta aperta. Aggiornare la pagina.");
        }
        return proposals.stream().filter(proposal -> proposal.getId().equals(proposalId)).findFirst()
            .orElseThrow(() -> new InvalidTransitionException("Proposta non trovata nello storico della richiesta."));
    }

    private void requireStatus(RequestStatus expected) {
        if (status != expected) {
            throw new InvalidTransitionException("Transizione non consentita dallo stato corrente.");
        }
    }
}
