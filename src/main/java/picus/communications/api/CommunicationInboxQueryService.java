package picus.communications.api;

/**
 * Contratto del modulo {@code communications} per il badge del menu (ADR-010 §3, §5).
 *
 * <p>Lo usa solo {@code shell}: nessun modulo di dominio dipende da {@code communications}.
 */
public interface CommunicationInboxQueryService {

    /**
     * Quante comunicazioni l'utente autenticato non ha ancora aperto.
     *
     * <p>Per un Operatore OPT conta le comunicazioni della sua organizzazione, per un operatore pagato
     * dal Banco le sue. Una comunicazione resta non letta finché non viene aperta dall'area comunicazioni.
     *
     * @return numero di comunicazioni non aperte; 0 per i ruoli senza area comunicazioni
     */
    long countUnreadForCurrentUser();
}
