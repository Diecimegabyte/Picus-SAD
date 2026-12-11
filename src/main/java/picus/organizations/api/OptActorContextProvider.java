package picus.organizations.api;

import java.util.Optional;
import java.util.UUID;

/**
 * Contratto SPI per risolvere l'identificativo dell'organizzazione OPT e dell'account
 * dell'utente corrente e coordinarsi con il ciclo di vita dell'account senza introdurre
 * dipendenze cicliche verso {@code identity} (US-34, #175).
 */
public interface OptActorContextProvider {

    /** Coppia identificativa account-organizzazione dell'operatore OPT bloccata nella transazione corrente. */
    record LockedOptActor(UUID accountId, UUID organizationId) {
    }

    /** Restituisce l'identificativo dell'OPT associata all'utente corrente, se ha ruolo {@code OPERATORE_OPT}. */
    Optional<UUID> currentOptOrganizationId();

    /** Restituisce l'identificativo dell'account corrente, se disponibile. */
    Optional<UUID> currentAccountId();

    /**
     * Blocca l'account fino al termine della transazione corrente e verifica che sia ancora
     * attivo (non revocato né anonimizzato), serializzando la scrittura con revoca e anonimizzazione (#175).
     */
    boolean lockAccountIfActive(UUID accountId);

    /**
     * Risolve l'operatore OPT autenticato senza inquinare il persistence context della transazione
     * corrente, acquisisce il lock pessimistico sull'account e verifica che sia tuttora attivo.
     */
    default Optional<LockedOptActor> lockCurrentOptActorIfActive() {
        Optional<UUID> accountId = currentAccountId();
        Optional<UUID> orgId = currentOptOrganizationId();
        if (accountId.isEmpty() || orgId.isEmpty()) {
            return Optional.empty();
        }
        if (!lockAccountIfActive(accountId.get())) {
            return Optional.empty();
        }
        return Optional.of(new LockedOptActor(accountId.get(), orgId.get()));
    }
}