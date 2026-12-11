package picus.organizations.api;

import java.util.Optional;
import java.util.UUID;

/**
 * Contratto SPI per risolvere l'identificativo dell'organizzazione OPT e dell'account
 * dell'utente corrente senza introdurre dipendenze cicliche verso {@code identity} (US-34).
 */
public interface OptActorContextProvider {

    /** Restituisce l'identificativo dell'OPT associata all'utente corrente, se ha ruolo {@code OPERATORE_OPT}. */
    Optional<UUID> currentOptOrganizationId();

    /** Restituisce l'identificativo dell'account corrente, se disponibile. */
    Optional<UUID> currentAccountId();
}