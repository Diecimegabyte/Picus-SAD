package picus.requests.application;

import java.util.List;
import java.util.UUID;
import picus.providers.api.ProviderView;

/**
 * Vista Banco separata dalla vista OPT: lo storico non esce dalle consultazioni autorizzate.
 *
 * @param appointment appuntamento della richiesta accettata; {@code null} se non è fissato
 */
public record BancoRequestDetails(RequestDetails request, Long number, List<ProposalDetails> proposals,
        ProposalDetails pendingProposal, List<ProviderView> candidates, UUID suggestedProviderId,
        BancoActions actions, AppointmentView appointment) {
    public BancoRequestDetails {
        proposals = List.copyOf(proposals);
        candidates = List.copyOf(candidates);
    }
}
