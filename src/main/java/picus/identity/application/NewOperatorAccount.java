package picus.identity.application;

import picus.identity.domain.OperatorType;

/**
 * Dati per creare l'account di un Operatore pagato dal Banco (US-01, criterio 1).
 *
 * @param username username di accesso
 * @param email email di accesso, usata anche come contatto
 * @param initialPassword password iniziale scelta dall'Amministratore e comunicata fuori dall'app
 * @param type tipologia
 * @param fullName nome e cognome
 * @param phone telefono
 */
public record NewOperatorAccount(
        String username,
        String email,
        String initialPassword,
        OperatorType type,
        String fullName,
        String phone) {
}
