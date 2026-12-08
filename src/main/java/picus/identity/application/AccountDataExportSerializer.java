package picus.identity.application;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Component;
import picus.identity.api.AccountDataSection;
import picus.identity.api.AccountDataSection.Entry;
import picus.identity.api.AccountDataSection.Field;

/**
 * Serializzatore UTF-8 per l'export GDPR dell'account in formato JSON e CSV (#175),
 * con neutralizzazione dei prefissi di formula nelle celle CSV.
 */
@Component
public class AccountDataExportSerializer {

    /**
     * Serializza i metadati dell'account e le sezioni di dominio in JSON UTF-8.
     *
     * @param exportedAt istante di generazione dell'export
     * @param accountFields campi anagrafici dell'account
     * @param sections sezioni raccolte dai moduli partecipanti
     * @return payload JSON UTF-8
     */
    public byte[] toJson(Instant exportedAt, List<Field> accountFields, List<AccountDataSection> sections) {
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
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Serializza i metadati dell'account e le sezioni di dominio in CSV UTF-8,
     * neutralizzando eventuali prefissi di formula ({@code =}, {@code +}, {@code -}, {@code @}).
     *
     * @param accountFields campi anagrafici dell'account
     * @param sections sezioni raccolte dai moduli partecipanti
     * @return payload CSV UTF-8
     */
    public byte[] toCsv(List<Field> accountFields, List<AccountDataSection> sections) {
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
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    static String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        String sanitized = neutralizeFormulaPrefix(value);
        boolean needsQuotes = sanitized.contains(",")
                || sanitized.contains("\"")
                || sanitized.contains("\n")
                || sanitized.contains("\r");
        String escaped = sanitized.replace("\"", "\"\"");
        return needsQuotes ? "\"" + escaped + "\"" : escaped;
    }

    static String neutralizeFormulaPrefix(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String trimmedLeading = value.stripLeading();
        if (!trimmedLeading.isEmpty() && isFormulaPrefix(trimmedLeading.charAt(0))) {
            return "'" + value;
        }
        return value;
    }

    private static boolean isFormulaPrefix(char ch) {
        return ch == '=' || ch == '+' || ch == '-' || ch == '@' || ch == '\t' || ch == '\r';
    }

    private static void appendCsvRow(StringBuilder sb, String section, String index, String field, String value) {
        sb.append(escapeCsv(section)).append(',')
                .append(escapeCsv(index)).append(',')
                .append(escapeCsv(field)).append(',')
                .append(escapeCsv(value)).append('\n');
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
}