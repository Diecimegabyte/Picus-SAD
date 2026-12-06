package picus.identity.application;

import java.nio.charset.StandardCharsets;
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
import picus.identity.api.AccountDataSection.Entry;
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
        List<Field> accountFields = buildAccountFields(account);
        List<AccountDataSection> sections = collectSections(account);

        String json = serializeJson(now, accountFields, sections);
        log.info("AUDIT_GDPR_EXPORT accountId={} format=JSON actorId={} timestamp={}",
                account.getId(), identity.currentUser().userId(), now);
        return json.getBytes(StandardCharsets.UTF_8);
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
        List<Field> accountFields = buildAccountFields(account);
        List<AccountDataSection> sections = collectSections(account);

        StringBuilder csv = new StringBuilder();
        csv.append("sezione,indice_record,campo,valore\n");
        for (Field field : accountFields) {
            appendCsvRow(csv, "account", "0", field.key(), field.value());
        }
        for (AccountDataSection section : sections) {
            List<Entry> entries = section.entries() == null ? List.of() : section.entries();
            for (int i = 0; i < entries.size(); i++) {
                String index = String.valueOf(i + 1);
                List<Field> fields = entries.get(i).fields() == null ? List.of() : entries.get(i).fields();
                for (Field field : fields) {
                    appendCsvRow(csv, section.section(), index, field.key(), field.value());
                }
            }
        }

        log.info("AUDIT_GDPR_EXPORT accountId={} format=CSV actorId={} timestamp={}",
                account.getId(), identity.currentUser().userId(), now);
        return csv.toString().getBytes(StandardCharsets.UTF_8);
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

    private static String serializeJson(Instant exportedAt, List<Field> accountFields,
                                        List<AccountDataSection> sections) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"exportedAt\": ").append(jsonString(exportedAt.toString())).append(",\n");
        sb.append("  \"account\": ");
        appendJsonFields(sb, accountFields, "  ");
        sb.append(",\n");
        sb.append("  \"sections\": [\n");
        for (int i = 0; i < sections.size(); i++) {
            AccountDataSection section = sections.get(i);
            sb.append("    {\n");
            sb.append("      \"section\": ").append(jsonString(section.section())).append(",\n");
            sb.append("      \"entries\": [\n");
            List<Entry> entries = section.entries() == null ? List.of() : section.entries();
            for (int j = 0; j < entries.size(); j++) {
                sb.append("        ");
                appendJsonFields(sb, entries.get(j).fields(), "        ");
                if (j < entries.size() - 1) {
                    sb.append(',');
                }
                sb.append('\n');
            }
            sb.append("      ]\n");
            sb.append("    }");
            if (i < sections.size() - 1) {
                sb.append(',');
            }
            sb.append('\n');
        }
        sb.append("  ]\n");
        sb.append("}\n");
        return sb.toString();
    }

    private static void appendJsonFields(StringBuilder sb, List<Field> fields, String indent) {
        List<Field> safeFields = fields == null ? List.of() : fields;
        sb.append("{\n");
        for (int i = 0; i < safeFields.size(); i++) {
            Field field = safeFields.get(i);
            sb.append(indent).append("  ")
                    .append(jsonString(field.key())).append(": ")
                    .append(jsonString(field.value()));
            if (i < safeFields.size() - 1) {
                sb.append(',');
            }
            sb.append('\n');
        }
        sb.append(indent).append('}');
    }

    private static String jsonString(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder(value.length() + 2);
        sb.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }

    private static void putIfPresent(Map<String, String> map, String key, Object value) {
        if (value != null) {
            map.put(key, value.toString());
        }
    }

    private static void appendCsvRow(StringBuilder sb, String section, String index, String field, String value) {
        sb.append(escapeCsv(section)).append(',')
                .append(escapeCsv(index)).append(',')
                .append(escapeCsv(field)).append(',')
                .append(escapeCsv(value)).append('\n');
    }

    private static String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
        String escaped = value.replace("\"", "\"\"");
        return needsQuotes ? "\"" + escaped + "\"" : escaped;
    }
}