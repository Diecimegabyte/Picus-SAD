package picus.identity.api;

import java.util.UUID;

/**
 * Vista di sola lettura di un account operatore pagato dal Banco (US-24, US-15).
 *
 * <p>Non contiene dati identificativi di assistiti (QS-03) né contatti o dati contrattuali (QS-04).
 *
 * @param id identificativo dell'account
 * @param username nome utente per l'accesso
 * @param displayName nome visualizzato dell'operatore o username di fallback
 * @param operatorType etichetta della tipologia dell'operatore (es. Interno o Esterno sul territorio)
 * @param active stato di attivazione dell'account
 * @param type tipologia strutturata dell'operatore
 */
public record OperatorAccountView(
        UUID id,
        String username,
        String displayName,
        String operatorType,
        boolean active,
        OperatorType type) {

    /**
     * Costruttore compatibile per chiamanti che non necessitano della tipologia strutturata.
     */
    public OperatorAccountView(
            UUID id,
            String username,
            String displayName,
            String operatorType,
            boolean active) {
        this(id, username, displayName, operatorType, active, null);
    }
}