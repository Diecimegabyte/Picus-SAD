package picus.identity.application;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.AccountDataSection;
import picus.identity.api.AccountDataSection.Field;
import picus.identity.api.AccountPrivacyParticipant;
import picus.identity.api.IdentityQueryService;
import picus.identity.domain.OperatorProfile;
import picus.identity.domain.OperatorProfileRepository;
import picus.identity.domain.PasswordResetTokenRepository;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationView;

/**
 * Orchestrazione dei diritti degli interessati sugli account gestiti (artt. 15, 17 e 20 GDPR, #175):
 * export strutturato JSON/CSV (escludendo credenziali e token) e anonimizzazione selettiva
 * cross-modulo.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('AMMINISTRATORE_ACCOUNT')")
public class AccountPrivacyService {

    private final UserAccountRepository userAccounts;
    private final OperatorProfileRepository operatorProfiles;
    private final PasswordResetTokenRepository passwordResetTokens;
    private final OrganizationQueryService organizationQueries;
    private final IdentityQueryService identity;
    private final List<AccountPrivacyParticipant> participants;
    private final AccountDataExportSerializer serializer;

    /**
     * Esporta i dati personali dell'account in formato JSON strutturato (artt. 15 e 20 GDPR).
     * Esclude sempre l'hash della password e i token di reset.
     *
     * @param accountId identificativo dell'account interessato
     * @return contenuto JSON UTF-8
     */
    @Transactional(readOnly = true)
    public byte[] exportAsJson(UUID accountId) {
        UserAccount account = findManaged(accountId);
        Instant now = Instant.now();
        byte[] payload = serializer.toJson(now, buildAccountFields(account), collectSections(account));
        log.info("AUDIT_GDPR_EXPORT accountId={} format=JSON actorId={} timestamp={}",
                account.getId(), identity.currentUser().userId(), now);
        return payload;
    }

    /**
     * Esporta i dati personali dell'account in formato CSV tabellare UTF-8 (artt. 15 e 20 GDPR).
     *
     * @param accountId identificativo dell'account interessato
     * @return contenuto CSV UTF-8
     */
    @Transactional(readOnly = true)
    public byte[] exportAsCsv(UUID accountId) {
        UserAccount account = findManaged(accountId);
        Instant now = Instant.now();
        byte[] payload = serializer.toCsv(buildAccountFields(account), collectSections(account));
        log.info("AUDIT_GDPR_EXPORT accountId={} format=CSV actorId={} timestamp={}",
                account.getId(), identity.currentUser().userId(), now);
        return payload;
    }

    /**
     * Anonimizza definitivamente l'account (preventivamente revocato), elimina profilo e token di reset
     * e invoca l'anonimizzazione selettiva su tutti i moduli partecipanti (art. 17.3.b GDPR).
     *
     * @param accountId identificativo dell'account da anonimizzare
     */
    @Transactional
    public void anonymizeAccount(UUID accountId) {
        UserAccount account = findManaged(accountId);
        Instant now = Instant.now();
        String actorUsername = identity.currentUser().username();
        UUID actorId = identity.currentUser().userId();

        account.anonymize(actorUsername, now);
        userAccounts.save(account);

        operatorProfiles.deleteById(accountId);
        passwordResetTokens.deleteByUserAccountId(accountId);

        for (AccountPrivacyParticipant participant : participants) {
            participant.anonymizeAccountData(accountId);
        }

        log.info("AUDIT_GDPR_ANONYMIZATION accountId={} actorId={} timestamp={}",
                account.getId(), actorId, now);
    }

    private UserAccount findManaged(UUID accountId) {
        if (accountId == null) {
            throw new AccountNotFoundException();
        }
        return userAccounts.findById(accountId)
                .filter(account -> AccountAdministrationService.MANAGED_ROLES.contains(account.getRole()))
                .orElseThrow(AccountNotFoundException::new);
    }

    private List<Field> buildAccountFields(UserAccount account) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("id", account.getId().toString());
        map.put("username", account.getUsername());
        map.put("email", account.getEmail());
        map.put("role", account.getRole().name());
        map.put("active", Boolean.toString(account.isActive()));
        map.put("anonymized", Boolean.toString(account.isAnonymized()));

        if (account.getOrganizationId() != null) {
            map.put("organizationId", account.getOrganizationId().toString());
            Optional<OrganizationView> org = organizationQueries.findById(account.getOrganizationId());
            org.ifPresent(o -> {
                map.put("organizationName", o.name());
                map.put("municipality", o.municipality());
            });
        }
        if (account.getRole() == Role.OPERATORE_PAGATO_DAL_BANCO) {
            operatorProfiles.findById(account.getId()).ifPresent(profile -> {
                map.put("operatorType", profile.getType().name());
                map.put("fullName", profile.getFullName());
                map.put("phone", profile.getPhone());
            });
        }
        putIfPresent(map, "createdBy", account.getCreatedBy());
        putIfPresent(map, "createdAt", account.getCreatedAt());
        putIfPresent(map, "updatedBy", account.getUpdatedBy());
        putIfPresent(map, "updatedAt", account.getUpdatedAt());
        putIfPresent(map, "revokedBy", account.getRevokedBy());
        putIfPresent(map, "revokedAt", account.getRevokedAt());
        putIfPresent(map, "anonymizedBy", account.getAnonymizedBy());
        putIfPresent(map, "anonymizedAt", account.getAnonymizedAt());

        List<Field> fields = new ArrayList<>(map.size());
        for (Map.Entry<String, String> entry : map.entrySet()) {
            fields.add(new Field(entry.getKey(), entry.getValue()));
        }
        return List.copyOf(fields);
    }

    private List<AccountDataSection> collectSections(UserAccount account) {
        List<AccountDataSection> sections = new ArrayList<>();
        for (AccountPrivacyParticipant participant : participants) {
            sections.add(participant.exportAccountData(account.getId(), account.getOrganizationId()));
        }
        return List.copyOf(sections);
    }

    private static void putIfPresent(Map<String, String> map, String key, Object value) {
        if (value != null) {
            map.put(key, value.toString());
        }
    }
}