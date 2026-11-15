package picus.requests.domain;

/** Esiti della singola proposta, distinti dai quattro stati della richiesta. */
public enum ProposalStatus {
    PENDING, ACCEPTED, REFUSED,
    /** Proposta ancora aperta quando il Banco rifiuta definitivamente la richiesta. */
    CANCELLED
}
