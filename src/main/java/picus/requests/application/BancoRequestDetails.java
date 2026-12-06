package picus.requests.application;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import picus.providers.api.ProviderView;

/**
 * Vista Banco separata dalla vista OPT: lo storico non esce dalle consultazioni autorizzate.
 * {@code candidateLoads} ha una voce per ogni candidato (US-31).
 */
public record BancoRequestDetails(RequestDetails request, Long number, List<ProposalDetails> proposals,
        ProposalDetails pendingProposal, List<ProviderView> candidates, UUID suggestedProviderId,
        BancoActions actions, Map<UUID, CandidateLoad> candidateLoads) {
    public BancoRequestDetails {
        proposals = List.copyOf(proposals);
        candidates = List.copyOf(candidates);
        candidateLoads = Map.copyOf(candidateLoads);
    }
}
