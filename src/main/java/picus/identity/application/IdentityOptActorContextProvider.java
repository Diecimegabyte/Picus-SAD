package picus.identity.application;

import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.stereotype.Component;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;
import picus.organizations.api.OptActorContextProvider;

/**
 * Adattatore che espone al modulo {@code organizations} l'identificativo dell'OPT e dell'account
 * dell'utente autenticato e il blocco transazionale {@link IdentityQueryService#lockIfActive(UUID)} (US-34, #175).
 */
@Component
@RequiredArgsConstructor
class IdentityOptActorContextProvider implements OptActorContextProvider {

    private final IdentityQueryService identity;

    @Override
    public Optional<UUID> currentOptOrganizationId() {
        try {
            CurrentUser user = identity.currentUser();
            if (user.role() == UserRole.OPERATORE_OPT) {
                return Optional.ofNullable(user.organizationId());
            }
            return Optional.empty();
        } catch (AuthenticationCredentialsNotFoundException e) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<UUID> currentAccountId() {
        try {
            return Optional.ofNullable(identity.currentUser().userId());
        } catch (AuthenticationCredentialsNotFoundException e) {
            return Optional.empty();
        }
    }

    @Override
    public boolean lockAccountIfActive(UUID accountId) {
        return identity.lockIfActive(accountId);
    }
}