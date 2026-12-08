package picus.identity.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.OperatorAccountView;
import picus.identity.api.OperatorContactView;
import picus.identity.api.UserRole;
import picus.identity.domain.OperatorProfile;
import picus.identity.domain.OperatorProfileRepository;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

/**
 * Restituisce l'utente autenticato per la richiesta corrente, letto dal contesto di sicurezza,
 * ed elenca gli operatori attivi.
 */
@Service
@RequiredArgsConstructor
class CurrentUserService implements IdentityQueryService {

    private final UserAccountRepository userAccounts;
    private final OperatorProfileRepository operatorProfiles;

    /**
     * Carica l'account dell'utente autenticato, con ruolo e organizzazione.
     *
     * @return l'utente corrente
     * @throws AuthenticationCredentialsNotFoundException se nessun utente è autenticato o l'account non esiste più
     */
    @Override
    @Transactional(readOnly = true)
    public CurrentUser currentUser() {
        UserAccount account = authenticatedAccount();
        return new CurrentUser(
                account.getId(),
                account.getUsername(),
                userRole(account.getRole()),
                account.getOrganizationId());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OperatorAccountView> currentOperator() {
        UserAccount account = authenticatedAccount();
        if (account.getRole() != Role.OPERATORE_PAGATO_DAL_BANCO) {
            return Optional.empty();
        }
        return Optional.of(toOperatorAccountView(account));
    }

    @Override
    @Transactional(readOnly = true)
    public List<OperatorAccountView> findActiveOperators() {
        return userAccounts.findByRoleInOrderByUsernameAsc(List.of(Role.OPERATORE_PAGATO_DAL_BANCO)).stream()
                .filter(UserAccount::isActive)
                .map(this::toOperatorAccountView)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OperatorContactView> findOperatorContact(UUID accountId) {
        if (accountId == null) {
            return Optional.empty();
        }
        // Telefono ed email degli operatori sono visibili solo al Banco (QS-04), qualunque modulo chiami.
        UserAccount current = authenticatedAccount();
        if (current.getRole() != Role.OPERATORE_BANCO) {
            throw new AccessDeniedException("Solo l'Operatore del Banco può consultare i contatti.");
        }
        return userAccounts.findById(accountId)
                .filter(account -> account.getRole() == Role.OPERATORE_PAGATO_DAL_BANCO)
                .map(account -> {
                    Optional<OperatorProfile> profile = operatorProfiles.findById(account.getId());
                    return new OperatorContactView(
                            account.getId(),
                            profile.map(OperatorProfile::getFullName).orElse(account.getUsername()),
                            profile.map(p -> p.getType().getLabel()).orElse("Interno"),
                            account.getEmail(),
                            profile.map(OperatorProfile::getPhone).orElse(null),
                            account.isActive(),
                            account.getUsername(),
                            profile.map(p -> publicOperatorType(p.getType())).orElse(picus.identity.api.OperatorType.INTERNO));
                });
    }

    private OperatorAccountView toOperatorAccountView(UserAccount account) {
        Optional<OperatorProfile> profile = operatorProfiles.findById(account.getId());
        String displayName = profile.map(OperatorProfile::getFullName).orElse(account.getUsername());
        String operatorTypeLabel = profile.map(p -> p.getType().getLabel()).orElse("Interno");
        picus.identity.api.OperatorType structuredType =
                profile.map(p -> publicOperatorType(p.getType())).orElse(picus.identity.api.OperatorType.INTERNO);
        return new OperatorAccountView(
                account.getId(),
                account.getUsername(),
                displayName,
                operatorTypeLabel,
                account.isActive(),
                structuredType);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean lockIfActive(UUID accountId) {
        return accountId != null && userAccounts.findLockedById(accountId).filter(UserAccount::isActive).isPresent();
    }

    private UserAccount authenticatedAccount() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new AuthenticationCredentialsNotFoundException("Nessun utente autenticato");
        }
        return userAccounts.findByUsernameOrEmail(authentication.getName())
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Utente autenticato non trovato"));
    }

    /** Switch senza default: una nuova tipologia di dominio non compila finché non ha una tipologia pubblica. */
    private static picus.identity.api.OperatorType publicOperatorType(picus.identity.domain.OperatorType type) {
        return switch (type) {
            case INTERNO -> picus.identity.api.OperatorType.INTERNO;
            case ESTERNO -> picus.identity.api.OperatorType.ESTERNO;
        };
    }

    /** Switch senza default: un nuovo ruolo di dominio non compila finché non ha un ruolo pubblico. */
    private static UserRole userRole(Role role) {
        return switch (role) {
            case OPERATORE_BANCO -> UserRole.OPERATORE_BANCO;
            case OPERATORE_OPT -> UserRole.OPERATORE_OPT;
            case OPERATORE_PAGATO_DAL_BANCO -> UserRole.OPERATORE_PAGATO_DAL_BANCO;
            case AMMINISTRATORE_ACCOUNT -> UserRole.AMMINISTRATORE_ACCOUNT;
        };
    }
}
