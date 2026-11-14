package picus.identity.application;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

/**
 * Restituisce l'utente autenticato per la richiesta corrente, letto dal contesto di sicurezza.
 */
@Service
@RequiredArgsConstructor
class CurrentUserService implements IdentityQueryService {

    private final UserAccountRepository userAccounts;

    /**
     * Carica l'account dell'utente autenticato, con ruolo e organizzazione.
     *
     * @return l'utente corrente
     * @throws AuthenticationCredentialsNotFoundException se nessun utente è autenticato o l'account non esiste più
     */
    @Override
    @Transactional(readOnly = true)
    public CurrentUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new AuthenticationCredentialsNotFoundException("Nessun utente autenticato");
        }
        UserAccount account = userAccounts.findByUsernameOrEmail(authentication.getName())
            .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Utente autenticato non trovato"));
        return new CurrentUser(
            account.getId(),
            account.getUsername(),
            UserRole.valueOf(account.getRole().name()),
            account.getOrganizationId());
    }
}
