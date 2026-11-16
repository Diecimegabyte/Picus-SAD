package picus.organizations.application;

/** L'OPT cercata non esiste. Il messaggio non rivela altro. */
public class OrganizationNotFoundException extends RuntimeException {

    /** Crea l'eccezione con un messaggio generico. */
    public OrganizationNotFoundException() {
        super("OPT non trovata");
    }
}
