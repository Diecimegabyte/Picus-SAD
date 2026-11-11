package it.unina.picus.identity.api;

import java.util.UUID;

/**
 * Vista di sola lettura dell'utente corrente.
 *
 * <p>Non contiene dati anagrafici né dati degli assistiti. Il campo {@code organizationId} è
 * {@code null} per gli utenti del Banco, che non appartengono a un'organizzazione richiedente.
 *
 * @param userId identificativo dell'utente
 * @param username nome con cui l'utente accede
 * @param role ruolo dell'utente
 * @param organizationId identificativo dell'organizzazione di appartenenza, {@code null} per gli utenti del Banco
 */
public record CurrentUser(UUID userId, String username, UserRole role, UUID organizationId) {
}
