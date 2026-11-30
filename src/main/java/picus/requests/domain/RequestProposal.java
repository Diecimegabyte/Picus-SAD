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

/** Tentativo di proposta: l'identità resta distinta anche riproponendo lo stesso erogatore. */
@Entity
@Table(name = "request_proposals", indexes = {
    @Index(name = "ix_request_proposals_request", columnList = "request_id"),
    @Index(name = "ix_request_proposals_provider", columnList = "provider_id")})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RequestProposal {
    @Id private UUID id;
    @Version private long version;
    @Column(nullable = false, updatable = false) private UUID providerId;
    @Column(nullable = false, updatable = false) private Instant proposedAt;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private ProposalStatus status;
    private Instant resolvedAt;

    RequestProposal(UUID providerId) {
        this.id = UUID.randomUUID();
        this.providerId = Objects.requireNonNull(providerId, "Erogatore obbligatorio");
        this.proposedAt = Instant.now();
        this.status = ProposalStatus.PENDING;
    }

    // Solo l'aggregato ServiceRequest modifica una proposta; nessun setter o repository autonomo.
    void accept() { resolve(ProposalStatus.ACCEPTED); }
    void refuse() { resolve(ProposalStatus.REFUSED); }
    void cancel() { resolve(ProposalStatus.CANCELLED); }

    private void resolve(ProposalStatus outcome) {
        if (status != ProposalStatus.PENDING) {
            throw new InvalidTransitionException("La proposta ha già ricevuto un esito.");
        }
        status = outcome;
        resolvedAt = Instant.now();
    }
}
