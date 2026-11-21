package picus.requests.domain;

import java.util.List;

/**
 * Una pagina di proposte già esitate, ciascuna con la sua pratica, dalla più recente.
 *
 * @param items coppie pratica-proposta della pagina
 * @param hasNext {@code true} se esistono proposte meno recenti oltre questa pagina
 */
public record ResolvedProposalPage(List<Item> items, boolean hasNext) {
    /**
     * Proposta esitata con la pratica a cui appartiene.
     *
     * @param request pratica della proposta
     * @param proposal proposta esitata
     */
    public record Item(ServiceRequest request, RequestProposal proposal) { }
}
