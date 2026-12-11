package picus.organizations.application;

/**
 * Segnala che l'anagrafica dell'OPT è stata modificata nel frattempo da un altro operatore
 * o tramite l'approvazione di una proposta (US-01, US-34).
 */
public class OrganizationConflictException extends RuntimeException {

    public OrganizationConflictException(String message) {
        super(message);
    }

    public OrganizationConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}