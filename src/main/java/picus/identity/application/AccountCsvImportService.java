package picus.identity.application;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import picus.identity.domain.OperatorType;
import picus.organizations.api.OrganizationQueryService;

/**
 * Importa gli account dal tracciato CSV provvisorio definito per US-19.
 *
 * <p>Il parser valida l'intero file prima di creare account; gli errori sui singoli dati vengono
 * invece riportati per riga, così le altre righe valide possono essere importate.
 */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('AMMINISTRATORE_ACCOUNT')")
public class AccountCsvImportService {

    static final List<String> HEADERS = List.of(
        "tipo", "username", "email", "password", "ragione_sociale", "codice_comune", "indirizzo",
        "codice_fiscale", "referente", "stato_opt", "tipologia_operatore", "nome_completo", "telefono");
    private static final int MAX_FILE_BYTES = 5_000_000;

    private final AccountAdministrationService accounts;
    private final OrganizationQueryService organizations;

    /**
     * Importa le righe valide del file e restituisce quelle scartate con il motivo.
     *
     * @param content bytes UTF-8 del file
     * @return riepilogo dell'importazione
     * @throws IllegalArgumentException se il file è vuoto, troppo grande, non UTF-8, o ha un CSV/intestazione
     *         strutturalmente non valido
     */
    public AccountCsvImportResult importCsv(byte[] content) {
        List<CsvRow> rows = parse(content);
        Map<String, Integer> headerIndexes = validateHeader(rows.get(0));
        validateRowStructure(rows);
        List<DiscardedAccountCsvRow> discardedRows = new ArrayList<>();
        Set<String> importedUsernames = new HashSet<>();
        Set<String> importedEmails = new HashSet<>();
        Set<String> importedOptTaxCodes = new HashSet<>();
        int imported = 0;

        for (int index = 1; index < rows.size(); index++) {
            CsvRow row = rows.get(index);
            if (row.values().stream().allMatch(String::isBlank)) {
                continue;
            }
            try {
                ImportRecord record = record(row, headerIndexes);
                String username = normalize(record.username());
                String email = normalize(record.email());
                if (importedUsernames.contains(username) || importedEmails.contains(email)) {
                    throw new IllegalArgumentException("Username o email duplicati nel file");
                }

                if (record.type().equals("OPT")) {
                    if (record.optStatus().equals("CESSATA")) {
                        discardedRows.add(discard(row, "OPT cessata"));
                        continue;
                    }
                    String taxCode = normalize(record.taxCode());
                    if (importedOptTaxCodes.contains(taxCode)) {
                        throw new IllegalArgumentException("Codice fiscale OPT duplicato nel file");
                    }
                    if (organizations.existsOptByTaxCode(taxCode)) {
                        throw new IllegalArgumentException("Codice fiscale OPT già presente in archivio");
                    }
                    accounts.createOptAccount(new NewOptAccount(record.username(), record.email(), record.password(),
                        record.organizationName(), record.municipalityCode(), record.address(), record.taxCode(),
                        record.contactPerson()));
                    importedOptTaxCodes.add(taxCode);
                } else if (record.type().equals("OPERATORE")) {
                    OperatorType type = parseOperatorType(record.operatorType());
                    accounts.createOperatorAccount(new NewOperatorAccount(record.username(), record.email(),
                        record.password(), type, record.fullName(), record.phone()));
                } else {
                    throw new IllegalArgumentException("Tipo non valido: usare OPT o OPERATORE");
                }

                importedUsernames.add(username);
                importedEmails.add(email);
                imported++;
            } catch (IllegalArgumentException exception) {
                discardedRows.add(discard(row, exception.getMessage()));
            }
        }

        return new AccountCsvImportResult(imported, discardedRows);
    }

    private static void validateRowStructure(List<CsvRow> rows) {
        for (int index = 1; index < rows.size(); index++) {
            CsvRow row = rows.get(index);
            if (!row.values().stream().allMatch(String::isBlank) && row.values().size() != HEADERS.size()) {
                throw csvError(row.lineNumber(), "numero di colonne diverso dall'intestazione");
            }
        }
    }

    private static List<CsvRow> parse(byte[] content) {
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException("Seleziona un file CSV non vuoto.");
        }
        if (content.length > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("Il file supera il limite di 5 MB.");
        }

        final String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(content))
                .toString();
        } catch (CharacterCodingException exception) {
            throw new IllegalArgumentException("Il file deve essere codificato in UTF-8.");
        }

        String csv = text.startsWith("\uFEFF") ? text.substring(1) : text;
        List<CsvRow> rows = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        boolean closedQuote = false;
        boolean hasContent = false;
        int lineNumber = 1;
        int recordLine = 1;

        for (int i = 0; i < csv.length(); i++) {
            char current = csv.charAt(i);
            if (quoted) {
                if (current == '"') {
                    if (i + 1 < csv.length() && csv.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        quoted = false;
                        closedQuote = true;
                    }
                } else {
                    field.append(current);
                    if (current == '\n') {
                        lineNumber++;
                    }
                }
                continue;
            }

            if (closedQuote && current != ';' && current != '\r' && current != '\n') {
                throw csvError(lineNumber, "caratteri dopo la chiusura di un campo tra virgolette");
            }
            if (current == '"' && field.length() == 0 && !closedQuote) {
                quoted = true;
                hasContent = true;
            } else if (current == '"') {
                throw csvError(lineNumber, "virgolette in un campo non delimitato");
            } else if (current == ';') {
                fields.add(field.toString());
                field.setLength(0);
                closedQuote = false;
                hasContent = true;
            } else if (current == '\r' || current == '\n') {
                fields.add(field.toString());
                if (hasContent || fields.stream().anyMatch(value -> !value.isEmpty())) {
                    rows.add(new CsvRow(recordLine, List.copyOf(fields)));
                }
                fields.clear();
                field.setLength(0);
                closedQuote = false;
                hasContent = false;
                if (current == '\r' && i + 1 < csv.length() && csv.charAt(i + 1) == '\n') {
                    i++;
                }
                lineNumber++;
                recordLine = lineNumber;
            } else {
                if (closedQuote) {
                    throw csvError(lineNumber, "caratteri dopo la chiusura di un campo tra virgolette");
                }
                field.append(current);
                hasContent |= !Character.isWhitespace(current);
            }
        }
        if (quoted) {
            throw csvError(recordLine, "campo tra virgolette non chiuso");
        }
        if (hasContent || !fields.isEmpty() || field.length() > 0) {
            fields.add(field.toString());
            rows.add(new CsvRow(recordLine, List.copyOf(fields)));
        }
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("Il file CSV non contiene intestazioni.");
        }
        return rows;
    }

    private static Map<String, Integer> validateHeader(CsvRow header) {
        List<String> normalized = header.values().stream()
            .map(value -> value.trim().toLowerCase(Locale.ROOT))
            .toList();
        if (normalized.size() != HEADERS.size()
                || !new HashSet<>(normalized).equals(new HashSet<>(HEADERS))) {
            throw new IllegalArgumentException(
                "Intestazione CSV non valida. Sono richieste le colonne: " + String.join("; ", HEADERS));
        }
        Map<String, Integer> indexes = new LinkedHashMap<>();
        for (int i = 0; i < normalized.size(); i++) {
            indexes.put(normalized.get(i), i);
        }
        return indexes;
    }

    private static ImportRecord record(CsvRow row, Map<String, Integer> indexes) {
        Map<String, String> values = new LinkedHashMap<>();
        for (String header : HEADERS) {
            String value = row.values().get(indexes.get(header));
            values.put(header, header.equals("password") ? value : value.trim());
        }
        String type = normalize(values.get("tipo"));
        require(values, "username", "Username");
        require(values, "email", "Email");
        require(values, "password", "Password");
        requireMaxLength(values, "username", 100, "Username");
        requireMaxLength(values, "email", 255, "Email");

        if (type.equals("OPT")) {
            String status = normalize(values.get("stato_opt"));
            if (!status.equals("ATTIVA") && !status.equals("CESSATA")) {
                throw new IllegalArgumentException("Stato OPT non valido: usare ATTIVA o CESSATA");
            }
            if (status.equals("CESSATA")) {
                return new ImportRecord(type, values.get("username"), values.get("email"), values.get("password"),
                    "", "", "", "", "", status, "", "", "");
            }
            require(values, "ragione_sociale", "Ragione sociale");
            require(values, "codice_comune", "Codice comune");
            require(values, "indirizzo", "Indirizzo");
            require(values, "codice_fiscale", "Codice fiscale");
            require(values, "referente", "Referente");
            requireMaxLength(values, "ragione_sociale", 255, "Ragione sociale");
            requireMaxLength(values, "codice_comune", 6, "Codice comune");
            requireMaxLength(values, "indirizzo", 255, "Indirizzo");
            requireMaxLength(values, "codice_fiscale", 255, "Codice fiscale");
            requireMaxLength(values, "referente", 255, "Referente");
        } else if (type.equals("OPERATORE")) {
            require(values, "tipologia_operatore", "Tipologia operatore");
            require(values, "nome_completo", "Nome completo");
            require(values, "telefono", "Telefono");
            requireMaxLength(values, "nome_completo", 255, "Nome completo");
            requireMaxLength(values, "telefono", 40, "Telefono");
        }
        return new ImportRecord(type, values.get("username"), values.get("email"), values.get("password"),
            values.get("ragione_sociale"), values.get("codice_comune"), values.get("indirizzo"),
            values.get("codice_fiscale"), values.get("referente"), values.get("stato_opt"),
            values.get("tipologia_operatore"), values.get("nome_completo"), values.get("telefono"));
    }

    private static void require(Map<String, String> values, String field, String label) {
        if (values.get(field).isBlank()) {
            throw new IllegalArgumentException(label + " obbligatorio");
        }
    }

    private static void requireMaxLength(Map<String, String> values, String field, int maximum, String label) {
        if (values.get(field).length() > maximum) {
            throw new IllegalArgumentException(label + " supera la lunghezza massima (" + maximum + ")");
        }
    }

    private static OperatorType parseOperatorType(String value) {
        try {
            return OperatorType.valueOf(normalize(value));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Tipologia operatore non valida: usare INTERNO o ESTERNO");
        }
    }

    private static String normalize(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private static DiscardedAccountCsvRow discard(CsvRow row, String reason) {
        return new DiscardedAccountCsvRow(row.lineNumber(), reason);
    }

    private static IllegalArgumentException csvError(int lineNumber, String reason) {
        return new IllegalArgumentException("CSV non valido alla riga " + lineNumber + ": " + reason + ".");
    }

    private record CsvRow(int lineNumber, List<String> values) {
    }

    private record ImportRecord(
            String type,
            String username,
            String email,
            String password,
            String organizationName,
            String municipalityCode,
            String address,
            String taxCode,
            String contactPerson,
            String optStatus,
            String operatorType,
            String fullName,
            String phone) {
    }
}
