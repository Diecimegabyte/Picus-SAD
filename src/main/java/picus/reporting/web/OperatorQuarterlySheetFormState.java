package picus.reporting.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.util.MultiValueMap;
import picus.reporting.domain.OperatorContractLevel;
import picus.reporting.domain.OperatorContractType;
import picus.reporting.domain.OperatorEmploymentType;
import picus.reporting.domain.OperatorSheetContent;
import picus.reporting.domain.SectionOneCategory;
import picus.reporting.domain.SectionOneEntry;
import picus.reporting.domain.ServiceNetworkNode;

/**
 * Stato grezzo dei campi del form della scheda trimestrale operatore (US-15), usato per il rendering
 * iniziale e per preservare quanto digitato dall'utente in caso di errori di validazione.
 */
public record OperatorQuarterlySheetFormState(
        String firstName,
        String lastName,
        String birthPlace,
        String birthDate,
        String taxCode,
        String operatorType,
        String contractType,
        String contractLevel,
        String hourlyGrossCost,
        String hoursWorked,
        String assistedHouseholdsCount,
        String totalBeneficiariesCount,
        String directAccessCount,
        Map<String, String> categoryCounts,
        Set<String> networkNodes,
        String serviceNetworkNotes,
        boolean signatureAccepted,
        String signatureName) {

    static final String COUNT_PREFIX = "count_";
    private static final Pattern DECIMAL_PATTERN = Pattern.compile("^\\d{1,6}(\\.\\d{1,2})?$");

    static OperatorQuarterlySheetFormState fromContent(OperatorSheetContent content) {
        Map<String, String> counts = new LinkedHashMap<>();
        for (SectionOneCategory category : SectionOneCategory.values()) {
            int value = content.categoryCounts().getOrDefault(category, 0);
            counts.put(category.name(), Integer.toString(value));
        }
        Set<String> nodes = new LinkedHashSet<>();
        for (ServiceNetworkNode node : content.networkNodes()) {
            nodes.add(node.name());
        }
        return new OperatorQuarterlySheetFormState(
                emptyIfNull(content.firstName()),
                emptyIfNull(content.lastName()),
                emptyIfNull(content.birthPlace()),
                content.birthDate() == null ? "" : content.birthDate().toString(),
                emptyIfNull(content.taxCode()),
                content.operatorType() == null ? "" : content.operatorType().name(),
                content.contractType() == null ? "" : content.contractType().name(),
                content.contractLevel() == null ? "" : content.contractLevel().name(),
                content.hourlyGrossCost() == null ? "" : content.hourlyGrossCost().toPlainString(),
                content.hoursWorked() == null ? "" : content.hoursWorked().toPlainString(),
                content.assistedHouseholdsCount() == null ? "" : Integer.toString(content.assistedHouseholdsCount()),
                content.totalBeneficiariesCount() == null ? "" : Integer.toString(content.totalBeneficiariesCount()),
                content.directAccessCount() == null ? "" : Integer.toString(content.directAccessCount()),
                Map.copyOf(counts),
                Set.copyOf(nodes),
                emptyIfNull(content.serviceNetworkNotes()),
                content.signatureAccepted(),
                emptyIfNull(content.signatureName()));
    }

    static ParseResult parse(MultiValueMap<String, String> params) {
        Set<String> errors = new LinkedHashSet<>();

        String firstName = raw(params, "firstName");
        String lastName = raw(params, "lastName");
        String birthPlace = raw(params, "birthPlace");
        String birthDateRaw = raw(params, "birthDate");
        String taxCode = raw(params, "taxCode");
        String operatorTypeRaw = raw(params, "operatorType");
        String contractType = raw(params, "contractType");
        String contractLevel = raw(params, "contractLevel");
        String hourlyGrossCostRaw = raw(params, "hourlyGrossCost");
        String hoursWorkedRaw = raw(params, "hoursWorked");
        String assistedHouseholdsRaw = raw(params, "assistedHouseholdsCount");
        String totalBeneficiariesRaw = raw(params, "totalBeneficiariesCount");
        String directAccessRaw = raw(params, "directAccessCount");
        String serviceNetworkNotes = raw(params, "serviceNetworkNotes");
        String signatureAcceptedRaw = raw(params, "signatureAccepted");
        boolean signatureAccepted = "true".equalsIgnoreCase(signatureAcceptedRaw)
                || "on".equalsIgnoreCase(signatureAcceptedRaw);
        String signatureName = raw(params, "signatureName");

        LocalDate birthDate = parseDate(birthDateRaw, errors);
        OperatorEmploymentType operatorType = parseEnum(OperatorEmploymentType.class, operatorTypeRaw,
                "Tipologia di operatore non valida.", errors);
        OperatorContractType contractTypeCode = parseEnum(OperatorContractType.class, contractType,
                "Scegli una tipologia contrattuale tra quelle della scheda.", errors);
        OperatorContractLevel contractLevelCode = parseEnum(OperatorContractLevel.class, contractLevel,
                "Scegli un'area o livello tra quelli della scheda.", errors);
        BigDecimal hourlyGrossCost = parseDecimal(hourlyGrossCostRaw, "Il costo orario lordo", errors);
        BigDecimal hoursWorked = parseDecimal(hoursWorkedRaw, "Le ore prestate", errors);
        Integer assistedHouseholdsCount = parseCount(assistedHouseholdsRaw, "Il numero di nuclei familiari", errors);
        Integer totalBeneficiariesCount = parseCount(totalBeneficiariesRaw, "Il totale dei destinatari finali", errors);
        Integer directAccessCount = parseCount(directAccessRaw, "Il numero di accessi diretti", errors);

        Map<String, String> rawCategoryCounts = new LinkedHashMap<>();
        Map<SectionOneCategory, Integer> parsedCategoryCounts = new EnumMap<>(SectionOneCategory.class);
        for (SectionOneCategory category : SectionOneCategory.values()) {
            String rawVal = raw(params, COUNT_PREFIX + category.name());
            rawCategoryCounts.put(category.name(), rawVal);
            if (!rawVal.isEmpty()) {
                Integer parsed = parseCount(rawVal, "Il conteggio per «" + category.getLabel() + "»", errors);
                if (parsed != null) {
                    parsedCategoryCounts.put(category, parsed);
                }
            }
        }

        Set<String> rawNodes = new LinkedHashSet<>();
        Set<ServiceNetworkNode> parsedNodes = EnumSet.noneOf(ServiceNetworkNode.class);
        List<String> nodeValues = params.get("networkNodes");
        if (nodeValues != null) {
            for (String nodeVal : nodeValues) {
                if (nodeVal == null || nodeVal.isBlank()) {
                    continue;
                }
                String trimmed = nodeVal.trim();
                rawNodes.add(trimmed);
                try {
                    parsedNodes.add(ServiceNetworkNode.valueOf(trimmed));
                } catch (IllegalArgumentException ex) {
                    errors.add("Voce della rete dei servizi non riconosciuta.");
                }
            }
        }

        OperatorQuarterlySheetFormState formState = new OperatorQuarterlySheetFormState(
                firstName,
                lastName,
                birthPlace,
                birthDateRaw,
                taxCode,
                operatorTypeRaw,
                contractType,
                contractLevel,
                hourlyGrossCostRaw,
                hoursWorkedRaw,
                assistedHouseholdsRaw,
                totalBeneficiariesRaw,
                directAccessRaw,
                Map.copyOf(rawCategoryCounts),
                Set.copyOf(rawNodes),
                serviceNetworkNotes,
                signatureAccepted,
                signatureName);

        OperatorSheetContent content = null;
        if (errors.isEmpty()) {
            try {
                content = new OperatorSheetContent(
                        firstName,
                        lastName,
                        birthPlace,
                        birthDate,
                        taxCode,
                        operatorType,
                        contractTypeCode,
                        contractLevelCode,
                        hourlyGrossCost,
                        hoursWorked,
                        assistedHouseholdsCount,
                        totalBeneficiariesCount,
                        directAccessCount,
                        parsedCategoryCounts,
                        parsedNodes,
                        serviceNetworkNotes,
                        signatureAccepted,
                        signatureName);
            } catch (IllegalArgumentException ex) {
                errors.add(ex.getMessage());
            }
        }

        return new ParseResult(formState, content, List.copyOf(errors));
    }

    public String categoryValue(SectionOneCategory category) {
        return categoryCounts.getOrDefault(category.name(), "0");
    }

    public boolean hasNetworkNode(ServiceNetworkNode node) {
        return networkNodes.contains(node.name());
    }

    private static String raw(MultiValueMap<String, String> params, String name) {
        String value = params.getFirst(name);
        return value == null ? "" : value.trim();
    }

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }

    private static LocalDate parseDate(String raw, Set<String> errors) {
        if (raw.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(raw);
        } catch (DateTimeParseException ex) {
            errors.add("Inserisci una data di nascita valida (formato AAAA-MM-GG).");
            return null;
        }
    }

    /** Codice di una scelta fissa del form: vuoto resta {@code null} (bozza), un codice sconosciuto è un errore. */
    private static <E extends Enum<E>> E parseEnum(Class<E> type, String raw, String error, Set<String> errors) {
        if (raw.isEmpty()) {
            return null;
        }
        try {
            return Enum.valueOf(type, raw);
        } catch (IllegalArgumentException ex) {
            errors.add(error);
            return null;
        }
    }

    private static BigDecimal parseDecimal(String raw, String label, Set<String> errors) {
        if (raw.isEmpty()) {
            return null;
        }
        String normalized = raw.replace(',', '.');
        if (!DECIMAL_PATTERN.matcher(normalized).matches()) {
            errors.add(label + " deve essere un numero valido con al massimo due cifre decimali (es. 25.50).");
            return null;
        }
        try {
            return new BigDecimal(normalized);
        } catch (NumberFormatException ex) {
            errors.add(label + " deve essere un numero valido (es. 25.50).");
            return null;
        }
    }

    private static Integer parseCount(String raw, String label, Set<String> errors) {
        if (raw.isEmpty()) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(raw);
            if (parsed < 0 || parsed > SectionOneEntry.MAX_COUNT) {
                errors.add(label + " deve essere compreso tra 0 e " + SectionOneEntry.MAX_COUNT + ".");
                return null;
            }
            return parsed;
        } catch (NumberFormatException ex) {
            errors.add(label + " deve essere un numero intero valido.");
            return null;
        }
    }

    record ParseResult(
            OperatorQuarterlySheetFormState form,
            OperatorSheetContent content,
            List<String> errors) {
    }
}
