package picus.requests.application;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import picus.providers.api.ProviderView;

/**
 * Vista Banco separata dalla vista OPT: lo storico non esce dalle consultazioni autorizzate.
 * {@code candidateLoads} ha una voce per ogni candidato (US-31).
 *
 * <p>{@code acceptedByCandidate} è il carico usato per l'ordine (US-08b, criterio 2) e {@code requestingOrganizationId}
 * l'OPT richiedente, riferimento della vicinanza: la pagina li mostra per spiegare l'ordine dei candidati.
 *
 * @param appointment appuntamento della richiesta accettata; {@code null} se non è fissato
 */
public record BancoRequestDetails(RequestDetails request, Long number, List<ProposalDetails> proposals,
        ProposalDetails pendingProposal, List<ProviderView> candidates, UUID suggestedProviderId,
        Map<UUID, Long> acceptedByCandidate, UUID requestingOrganizationId, BancoActions actions,
        AppointmentView appointment, Map<UUID, CandidateLoad> candidateLoads,
        List<AppointmentHistoryView> appointmentHistory) {
    public BancoRequestDetails {
        proposals = List.copyOf(proposals);
        candidates = List.copyOf(candidates);
        acceptedByCandidate = Map.copyOf(acceptedByCandidate);
        candidateLoads = Map.copyOf(candidateLoads);
    }
}
