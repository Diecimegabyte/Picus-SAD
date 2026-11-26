package picus.identity.api;

import java.util.UUID;

/**
 * Dati di contatto di un Operatore pagato dal Banco (US-06, QS-04).
 *
 * <p>Usata solo dalla scheda operatore che vede il Banco: non va esposta ad altri ruoli.
 *
 * @param id identificativo dell'account
 * @param fullName nome visualizzato o username di fallback
 * @param typeLabel tipologia dell'operatore (es. Interno)
 * @param email email dell'account
 * @param phone telefono, assente senza profilo
 * @param active stato di attivazione dell'account
 * @param username nome utente dell'account
 * @param operatorType tipologia strutturata dell'operatore
 */
public record OperatorContactView(
        UUID id,
        String fullName,
        String typeLabel,
        String email,
        String phone,
        boolean active,
        String username,
        OperatorType operatorType) {

    /**
     * Costruttore compatibile per chiamanti che non necessitano di username e tipologia strutturata.
     */
    public OperatorContactView(
            UUID id,
            String fullName,
            String typeLabel,
            String email,
            String phone,
            boolean active) {
        this(id, fullName, typeLabel, email, phone, active, null, null);
    }
}
