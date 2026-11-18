package picus.requests.domain;

import static org.assertj.core.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ServiceRequestTests {
    private final UUID organizationId = UUID.randomUUID();
    private final UUID measureId = UUID.randomUUID();
    private final UUID providerId = UUID.randomUUID();
    private ServiceRequest request() { return new ServiceRequest(organizationId, measureId, RecipientType.SINGOLO, "Bisogno di sostegno"); }

    @Test void creationAndAcceptance() {
        var r = request();
        assertThat(r.getOrganizationId()).isEqualTo(organizationId);
        assertThat(r.getMeasureId()).isEqualTo(measureId);
        assertThat(r.getRecipientType()).isEqualTo(RecipientType.SINGOLO);
        assertThat(r.getStatus()).isEqualTo(RequestStatus.INVIATA);
        assertThat(r.getCreatedAt()).isNotNull();
        r.takeCharge();
        assertThat(r.getTakenChargeAt()).isNotNull();
        UUID proposalId = r.proposeToProvider(providerId);
        r.recordAcceptance(proposalId);
        assertThat(r.getStatus()).isEqualTo(RequestStatus.ACCETTATA);
        assertThat(r.getResolvedAt()).isNotNull();
        assertThatThrownBy(r::takeCharge).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> r.reject("Non disponibile")).isInstanceOf(IllegalStateException.class);
    }

    @Test void onlyOneProposalAndIntermediateRefusalKeepsWorkingState() {
        var r = request();r.takeCharge();UUID proposalId = r.proposeToProvider(providerId);
        assertThatThrownBy(() -> r.proposeToProvider(UUID.randomUUID())).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> r.recordProviderRefusal(UUID.randomUUID())).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> r.recordAcceptance(null)).isInstanceOf(IllegalStateException.class);
        r.recordProviderRefusal(proposalId);
        assertThat(r.getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        assertThat(r.getPendingProposalId()).isNull();
        var next = UUID.randomUUID();UUID nextProposalId = r.proposeToProvider(next);r.recordAcceptance(nextProposalId);
        assertThat(r.getProposals()).extracting(RequestProposal::getProviderId).containsExactly(providerId, next);
        assertThat(r.getProposals()).extracting(RequestProposal::getStatus)
            .containsExactly(ProposalStatus.REFUSED, ProposalStatus.ACCEPTED);
    }

    @Test void finalRejectionDoesNotNeedAnActiveProposal() {
        var r = request();r.takeCharge();r.reject("  Nessuna soluzione disponibile  ");
        assertThat(r.getStatus()).isEqualTo(RequestStatus.RIFIUTATA);
        assertThat(r.getRejectionReason()).isEqualTo("Nessuna soluzione disponibile");
        assertThat(r.getResolvedAt()).isNotNull();
    }

    @Test void cannotAcceptWithoutProposalOrProposeBeforeTakingCharge() {
        var r = request();
        assertThatThrownBy(() -> r.proposeToProvider(providerId)).isInstanceOf(IllegalStateException.class);
        r.takeCharge();
        assertThatThrownBy(() -> r.recordAcceptance(providerId)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> r.proposeToProvider(null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest @NullAndEmptySource @ValueSource(strings = {" ", "\t"})
    void rejectionWithoutReasonIsFinalAndStoresNoReason(String reason) {
        var r = request();r.takeCharge();
        r.reject(reason);
        assertThat(r.getStatus()).isEqualTo(RequestStatus.RIFIUTATA);
        assertThat(r.getRejectionReason()).isNull();
        assertThat(r.getResolvedAt()).isNotNull();
    }

    @Test void longRejectionAndPersonalDataAreRejected() {
        var r = request();r.takeCharge();
        assertThatThrownBy(() -> r.reject("x".repeat(501))).isInstanceOf(IllegalArgumentException.class);
        assertThat(r.getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        assertThatThrownBy(() -> r.reject("CF RSSMRA85T10A562S")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test void requiredReferencesCannotBeNull() {
        assertThatThrownBy(() -> new ServiceRequest(null, measureId, RecipientType.SINGOLO, "Nota")).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new ServiceRequest(organizationId, null, RecipientType.SINGOLO, "Nota")).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new ServiceRequest(organizationId, measureId, null, "Nota")).isInstanceOf(NullPointerException.class);
    }
}
