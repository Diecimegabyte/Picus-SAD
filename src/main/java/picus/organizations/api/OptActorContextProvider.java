package picus.organizations.api;

import java.util.Optional;
import java.util.UUID;

/**
 * Contratto SPI per risolvere l'identificativo dell'organizzazione OPT e dell'account
 * dell'utente corrente e coordinarsi con il ciclo di vita dell'account senza introdurre
 * dipendenze cicliche verso {@code identity} (US-34, #175).
 */
public interface OptActorContextProvider {

    /** Restituisce l'identificativo dell'OPT associata all'utente corrente, se ha ruolo {@code OPERATORE_OPT}. */
    Optional<UUID> currentOptOrganizationId();

    /** Restituisce l'identificativo dell'account corrente, se disponibile. */
    Optional<UUID> currentAccountId();

    /**
     * Blocca l'account fino al termine della transazione corrente e verifica che sia ancora
     * attivo (non revocato né anonimizzato), serializzando la scrittura con revoca e anonimizzazione (#175).
     */
    boolean lockAccountIfActive(UUID accountId);
}