package picus.requests.application;

import java.util.List;

/** Vista Banco separata dalla vista OPT: lo storico non esce dalle consultazioni autorizzate. */
public record BancoRequestDetails(RequestDetails request, List<ProposalDetails> proposals,
        ProposalDetails pendingProposal) {
    public BancoRequestDetails {
        proposals = List.copyOf(proposals);
    }
}
