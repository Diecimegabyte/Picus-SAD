package picus.identity.application;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.audit.api.AuditEventRecorder;
import picus.audit.api.AuditEventType;
import picus.audit.api.AuditTargetType;
import picus.identity.api.IdentityQueryService;
import picus.identity.domain.OperatorProfile;
import picus.identity.domain.OperatorProfileRepository;
import picus.identity.domain.OperatorType;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;
import picus.organizations.api.OrganizationAdministrationService;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationView;

/**
 * Gestione manuale degli account di OPT e di Operatori pagati dal Banco (US-01).
 *
 * <ul>
 *   <li>Ogni metodo richiede il ruolo Amministratore Account (criterio 5, QS-02), anche se le pagine
 *       {@code /admin/**} sono già protette per ruolo.</li>
 *   <li>Il sistema non invia le credenziali (criterio 2): l'Amministratore sceglie la password iniziale
 *       e la comunica fuori dall'app. L'account nasce con l'obbligo di cambiarla al primo accesso (ADR-005).</li>
 *   <li>La revoca disattiva l'account senza cancellarlo ed è definitiva (criteri 3 e 4). Un account
 *       revocato non si modifica più.</li>
 *   <li>Creazione, modifica e revoca registrano autore e data (QS-02); nei log applicativi vengono
 *       scritti solo gli identificativi tecnici ({@code UUID}) senza username né email (QS-03).</li>
 *   <li>Gli account del Banco e degli altri Amministratori non sono gestibili da qui: per questo servizio
 *       non esistono.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('AMMINISTRATORE_ACCOUNT')")
public class AccountAdministrationService {

    /** Ruoli degli account che l'Amministratore gestisce con US-01. */
    static final Set<Role> MANAGED_ROLES = EnumSet.of(Role.OPERATORE_OPT, Role.OPERATORE_PAGATO_DAL_BANCO);

    private final UserAccountRepository userAccounts;
    private final OperatorProfileRepository operatorProfiles;
    private final PasswordEncoder passwordEncoder;
    private final IdentityQueryService identity;
    private final OrganizationAdministrationService organizationAdministration;
    private final OrganizationQueryService organizationQueries;
    private final AuditEventRecorder auditEvents;

    /**
     * Elenca gli account gestiti, anche revocati, in ordine di username.
     *
     * @return gli account di OPT e di Operatori pagati dal Banco
     */
    @Transactional(readOnly = true)
    public List<ManagedAccount> listAccounts() {
        return userAccounts.findByRoleInOrderByUsernameAsc(MANAGED_ROLES).stream()
            .map(this::view)
            .toList();
    }

    /**
     * Restituisce un account gestito.
     *
     * @param accountId identificativo dell'account
     * @return l'account
     * @throws AccountNotFoundException se l'account non esiste o non è gestito
     */
    @Transactional(readOnly = true)
    public ManagedAccount find(UUID accountId) {
        return view(findManaged(accountId));
    }

    /**
     * Crea l'anagrafica di una OPT e il suo unico account (US-01, criterio 1).
     *
     * @param command dati dell'account e dell'OPT
     * @return identificativo del nuovo account
     * @throws IllegalArgumentException se un dato manca o non è valido, o username o email sono già in uso
     */
    @Transactional
    public UUID createOptAccount(NewOptAccount command) {
        String actor = actor();
        String username = normalizedUsername(command.username());
        String email = normalizedEmail(command.email());
        checkNewCredentials(username, email, command.initialPassword());
        UUID organizationId = organizationAdministration.registerOpt(
            command.name(), command.municipalityCode(), command.address(), command.taxCode(), command.contactPerson());
        UserAccount account = newAccount(username, email, command.initialPassword(), Role.OPERATORE_OPT,
            organizationId, actor);
        auditEvents.record(AuditEventType.ACCOUNT_OPT_CREATO, actor, AuditTargetType.ACCOUNT,
            account.getId().toString(), account.getUsername());
        log.info("Account OPT {} creato da {}", account.getId(), actorId());
        return account.getId();
    }

    /**
     * Crea l'account di un Operatore pagato dal Banco con il suo profilo (US-01, criterio 1).
     *
     * @param command dati dell'account e dell'operatore
     * @return identificativo del nuovo account
     * @throws IllegalArgumentException se un dato manca o non è valido, o username o email sono già in uso
     */
    @Transactional
    public UUID createOperatorAccount(NewOperatorAccount command) {
        String actor = actor();
        String username = normalizedUsername(command.username());
        String email = normalizedEmail(command.email());
        checkNewCredentials(username, email, command.initialPassword());
        UserAccount account = newAccount(username, email, command.initialPassword(),
            Role.OPERATORE_PAGATO_DAL_BANCO, null, actor);
        // Se il profilo non è valido, l'eccezione annulla anche la creazione dell'account.
        operatorProfiles.save(new OperatorProfile(account.getId(), command.type(), command.fullName(), command.phone()));
        auditEvents.record(AuditEventType.ACCOUNT_OPERATORE_CREATO, actor, AuditTargetType.ACCOUNT,
            account.getId().toString(), account.getUsername());
        log.info("Account operatore {} creato da {}", account.getId(), actorId());
        return account.getId();
    }

    /**
     * Modifica l'email di accesso di un account OPT. L'anagrafica dell'OPT si modifica nel modulo
     * {@code organizations}.
     *
     * @param accountId identificativo dell'account
     * @param email nuova email
     * @throws AccountNotFoundException se l'account non esiste o non è di una OPT
     * @throws IllegalArgumentException se l'email non è valida o è già in uso
     * @throws IllegalStateException se l'account è revocato
     */
    @Transactional
    public void updateOptAccount(UUID accountId, String email) {
        UserAccount account = findEditable(accountId, Role.OPERATORE_OPT);
        String actor = actor();
        if (!changeEmailIfNeeded(account, normalizedEmail(email), actor)) {
            return;
        }
        account.recordUpdate(actor, Instant.now());
        userAccounts.save(account);
        auditEvents.record(AuditEventType.ACCOUNT_MODIFICATO, actor, AuditTargetType.ACCOUNT,
            account.getId().toString(), account.getUsername());
        log.info("Account OPT {} modificato da {}", account.getId(), actorId());
    }

    /**
     * Modifica email e profilo di un Operatore pagato dal Banco. Se l'operatore non ha ancora un
     * profilo (account demo), lo crea.
     *
     * @param accountId identificativo dell'account
     * @param email nuova email
     * @param type tipologia
     * @param fullName nome e cognome
     * @param phone telefono
     * @throws AccountNotFoundException se l'account non esiste o non è di un operatore
     * @throws IllegalArgumentException se un dato manca o non è valido, o l'email è già in uso
     * @throws IllegalStateException se l'account è revocato
     */
    @Transactional
    public void updateOperatorAccount(UUID accountId, String email, OperatorType type, String fullName,
            String phone) {
        UserAccount account = findEditable(accountId, Role.OPERATORE_PAGATO_DAL_BANCO);
        String actor = actor();
        Optional<OperatorProfile> existing = operatorProfiles.findById(accountId);
        OperatorProfile profile = existing
            .orElseGet(() -> new OperatorProfile(accountId, type, fullName, phone));
        OperatorType previousType = profile.getType();
        String previousFullName = profile.getFullName();
        String previousPhone = profile.getPhone();
        profile.update(type, fullName, phone);
        boolean profileChanged = existing.isEmpty()
            || previousType != profile.getType()
            || !Objects.equals(previousFullName, profile.getFullName())
            || !Objects.equals(previousPhone, profile.getPhone());
        boolean emailChanged = changeEmailIfNeeded(account, normalizedEmail(email), actor);
        if (!profileChanged && !emailChanged) {
            return;
        }
        account.recordUpdate(actor, Instant.now());
        operatorProfiles.save(profile);
        userAccounts.save(account);
        auditEvents.record(AuditEventType.ACCOUNT_MODIFICATO, actor, AuditTargetType.ACCOUNT,
            account.getId().toString(), account.getUsername());
        log.info("Account operatore {} modificato da {}", account.getId(), actorId());
    }

    /**
     * Revoca un account: l'utente non può più accedere né vedere i propri dati (US-01, criteri 3 e 4).
     * Le sessioni già aperte vengono chiuse alla richiesta successiva.
     *
     * @param accountId identificativo dell'account
     * @throws AccountNotFoundException se l'account non esiste o non è gestito
     * @throws IllegalStateException se l'account è già revocato
     */
    @Transactional
    public void revoke(UUID accountId) {
        UserAccount account = findManaged(accountId);
        String actor = actor();
        account.revoke(actor, Instant.now());
        userAccounts.save(account);
        auditEvents.record(AuditEventType.ACCOUNT_REVOCATO, actor, AuditTargetType.ACCOUNT,
            account.getId().toString(), account.getUsername());
        log.info("Account {} revocato da {}", account.getId(), actorId());
    }

    private UserAccount newAccount(String username, String email, String initialPassword, Role role,
            UUID organizationId, String actor) {
        UserAccount account = new UserAccount(
            username, email, passwordEncoder.encode(initialPassword), role, organizationId, true);
        account.recordCreation(actor, Instant.now());
        return userAccounts.save(account);
    }

    private void checkNewCredentials(String username, String email, String initialPassword) {
        if (username == null || username.isBlank() || username.contains("@")) {
            throw new IllegalArgumentException("Lo username è obbligatorio e non può contenere '@'");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("L'email non è valida");
        }
        if (initialPassword == null) {
            throw new IllegalArgumentException("La password iniziale è obbligatoria");
        }
        PasswordService.checkLength(initialPassword);
        if (userAccounts.existsByUsername(username)) {
            throw new IllegalArgumentException("Lo username è già in uso");
        }
        if (userAccounts.existsByEmail(email)) {
            throw new IllegalArgumentException("L'email è già in uso");
        }
    }

    private boolean changeEmailIfNeeded(UserAccount account, String email, String actor) {
        if (email == null || email.equals(account.getEmail())) {
            return false;
        }
        if (userAccounts.existsByEmail(email)) {
            throw new IllegalArgumentException("L'email è già in uso");
        }
        account.changeEmail(email, actor, Instant.now());
        return true;
    }

    private UserAccount findEditable(UUID accountId, Role role) {
        UserAccount account = findManaged(accountId);
        if (account.getRole() != role) {
            throw new AccountNotFoundException();
        }
        if (!account.isActive()) {
            throw new IllegalStateException("L'account è revocato e non si può modificare");
        }
        return account;
    }

    private UserAccount findManaged(UUID accountId) {
        if (accountId == null) {
            throw new AccountNotFoundException();
        }
        return userAccounts.findById(accountId)
            .filter(account -> MANAGED_ROLES.contains(account.getRole()))
            .orElseThrow(AccountNotFoundException::new);
    }

    private ManagedAccount view(UserAccount account) {
        Optional<OrganizationView> organization = organizationQueries.findById(account.getOrganizationId());
        Optional<OperatorProfile> profile = account.getRole() == Role.OPERATORE_PAGATO_DAL_BANCO
            ? operatorProfiles.findById(account.getId())
            : Optional.empty();
        return new ManagedAccount(
            account.getId(),
            account.getUsername(),
            account.getEmail(),
            account.getRole(),
            account.isActive(),
            account.getOrganizationId(),
            organization.map(OrganizationView::name).orElse(null),
            organization.map(OrganizationView::municipality).orElse(null),
            profile.map(OperatorProfile::getType).orElse(null),
            profile.map(OperatorProfile::getFullName).orElse(null),
            profile.map(OperatorProfile::getPhone).orElse(null),
            account.getCreatedBy(),
            account.getCreatedAt(),
            account.getUpdatedBy(),
            account.getUpdatedAt(),
            account.getRevokedBy(),
            account.getRevokedAt());
    }

    private String actor() {
        return identity.currentUser().username();
    }

    private UUID actorId() {
        return identity.currentUser().userId();
    }

    private static String normalizedUsername(String username) {
        return username == null ? null : username.trim().toLowerCase(Locale.ROOT);
    }

    private static String normalizedEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}