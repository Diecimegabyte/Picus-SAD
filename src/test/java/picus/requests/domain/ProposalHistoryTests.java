package picus.requests.domain;

import static org.assertj.core.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProposalHistoryTests {
    private ServiceRequest workingRequest() {
        var request = new ServiceRequest(UUID.randomUUID(), UUID.randomUUID(), RecipientType.SINGOLO, "Sostegno richiesto");
        request.takeCharge();
        return request;
    }

    @Test void repeatedProviderGetsDistinctAttemptsAndOldResponsesAreRejected() {
        var request = workingRequest();
        UUID providerId = UUID.randomUUID();
        UUID first = request.proposeToProvider(providerId);
        var firstAttempt = request.getProposals().getFirst();
        assertThat(firstAttempt.getStatus()).isEqualTo(ProposalStatus.PENDING);
        assertThat(firstAttempt.getProposedAt()).isNotNull();
        assertThat(firstAttempt.getResolvedAt()).isNull();
        request.recordProviderRefusal(first);
        UUID second = request.proposeToProvider(providerId);
        assertThat(second).isNotEqualTo(first).isNotEqualTo(providerId);
        assertThatThrownBy(() -> request.recordProviderRefusal(first)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> request.recordAcceptance(first)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> request.recordAcceptance(providerId)).isInstanceOf(IllegalStateException.class);
        assertThat(request.getPendingProposalId()).isEqualTo(second);
        assertThat(request.getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        assertThat(firstAttempt.getStatus()).isEqualTo(ProposalStatus.REFUSED);
        assertThat(firstAttempt.getResolvedAt()).isAfterOrEqualTo(firstAttempt.getProposedAt());
        request.recordAcceptance(second);
        assertThat(request.getPendingProposalId()).isNull();
        assertThat(request.getProposals()).extracting(RequestProposal::getStatus)
            .containsExactly(ProposalStatus.REFUSED, ProposalStatus.ACCEPTED);
        assertThat(request.getStatus()).isEqualTo(RequestStatus.ACCETTATA);
    }

    @Test void finalRejectionClosesPendingProposalWithoutDeletingHistory() {
        var request = workingRequest();
        UUID proposal = request.proposeToProvider(UUID.randomUUID());
        request.reject("Nessuna soluzione disponibile");
        assertThat(request.getPendingProposalId()).isNull();
        assertThat(request.getStatus()).isEqualTo(RequestStatus.RIFIUTATA);
        assertThat(request.getProposals()).hasSize(1);
        assertThat(request.getProposals().getFirst().getId()).isEqualTo(proposal);
        assertThat(request.getProposals().getFirst().getStatus()).isEqualTo(ProposalStatus.CANCELLED);
        assertThat(request.getProposals().getFirst().getResolvedAt()).isNotNull();
        assertThatThrownBy(() -> request.recordAcceptance(proposal)).isInstanceOf(IllegalStateException.class);
    }

    @Test void invalidRejectionDoesNotCancelTheOpenProposal() {
        var request = workingRequest();
        UUID proposal = request.proposeToProvider(UUID.randomUUID());
        assertThatThrownBy(() -> request.reject("x".repeat(501))).isInstanceOf(IllegalArgumentException.class);
        assertThat(request.getPendingProposalId()).isEqualTo(proposal);
        assertThat(request.getProposals().getFirst().getStatus()).isEqualTo(ProposalStatus.PENDING);
    }

    @Test void historyCannotBeRemovedAndClosedAttemptCannotBeRewritten() {
        var request = workingRequest();
        UUID proposal = request.proposeToProvider(UUID.randomUUID());
        request.recordProviderRefusal(proposal);
        assertThatThrownBy(() -> request.getProposals().clear()).isInstanceOf(UnsupportedOperationException.class);
        var closed = request.getProposals().getFirst();
        assertThatThrownBy(closed::accept).isInstanceOf(IllegalStateException.class);
        assertThat(closed.getStatus()).isEqualTo(ProposalStatus.REFUSED);
    }

    @Test void missingProviderDoesNotAppendAnAttempt() {
        var request = workingRequest();
        assertThatThrownBy(() -> request.proposeToProvider(null)).isInstanceOf(NullPointerException.class);
        assertThat(request.getProposals()).isEmpty();
        assertThat(request.getPendingProposalId()).isNull();
    }
}
