package picus.organizations.application;

/**
 * Segnala che la proposta di modifica è già stata valutata da un altro revisore oppure
 * che i campi oggetto della proposta sono stati modificati nel frattempo (US-34).
 */
public class ProposalConflictException extends RuntimeException {

    public ProposalConflictException(String message) {
        super(message);
    }

    public ProposalConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}