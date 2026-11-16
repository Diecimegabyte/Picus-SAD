package picus.requests.application;

import java.util.List;
import picus.providers.api.ProviderView;

/** Vista Banco separata dalla vista OPT: lo storico non esce dalle consultazioni autorizzate. */
public record BancoRequestDetails(RequestDetails request, List<ProposalDetails> proposals,
        ProposalDetails pendingProposal, List<ProviderView> candidates, BancoActions actions) {
    public BancoRequestDetails {
        proposals = List.copyOf(proposals);
        candidates = List.copyOf(candidates);
    }
}
