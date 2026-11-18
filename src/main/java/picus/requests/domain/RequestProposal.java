package picus.requests.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Embedded;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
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
@Table(name = "request_proposals")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RequestProposal {
    @Id private UUID id;
    @Version private long version;
    @Column(nullable = false, updatable = false) private UUID providerId;
    @Column(nullable = false, updatable = false) private Instant proposedAt;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private ProposalStatus status;
    private Instant resolvedAt;
    @Embedded private Appointment appointment;

    RequestProposal(UUID providerId) {
        this(providerId, null);
    }

    RequestProposal(UUID providerId, Appointment appointment) {
        this.id = UUID.randomUUID();
        this.providerId = Objects.requireNonNull(providerId, "Erogatore obbligatorio");
        this.proposedAt = Instant.now();
        this.status = ProposalStatus.PENDING;
        this.appointment = appointment;
    }

    // Solo l'aggregato ServiceRequest modifica una proposta; nessun setter o repository autonomo.
    void accept() {
        if (appointment != null && !appointment.getScheduledAt().isAfter(Instant.now())) {
            throw new IllegalArgumentException("L'appuntamento proposto è trascorso. Concordare una nuova proposta.");
        }
        resolve(ProposalStatus.ACCEPTED);
    }
    void acceptWithAppointment(Appointment confirmed) {
        Appointment chosen = appointment == null ? confirmed : appointment;
        if (chosen == null || !chosen.getScheduledAt().isAfter(Instant.now())) {
            throw new IllegalArgumentException("Confermare un appuntamento con data e ora future e luogo.");
        }
        accept();
        appointment = chosen;
    }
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
