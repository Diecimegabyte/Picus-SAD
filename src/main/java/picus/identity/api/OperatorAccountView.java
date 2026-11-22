package picus.identity.api;

import java.util.UUID;

/**
 * Vista di sola lettura di un account operatore pagato dal Banco (US-24).
 *
 * <p>Non contiene dati identificativi di assistiti (QS-03) né note riservate.
 *
 * @param id identificativo dell'account
 * @param username nome utente per l'accesso
 * @param displayName nome visualizzato dell'operatore o username di fallback
 * @param operatorType tipologia dell'operatore (es. Interno o Esterno sul territorio)
 * @param active stato di attivazione dell'account
 */
public record OperatorAccountView(
        UUID id,
        String username,
        String displayName,
        String operatorType,
        boolean active) {
}
