package picus.reporting.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import picus.shared.domain.EmailAddressDetector;
import picus.shared.domain.ItalianTaxCodeDetector;
import picus.shared.domain.TaxCodeBirthData;

/**
 * Contenuto normalizzato della scheda trimestrale dell'operatore pagato dal Banco (US-15, OQ-06).
 *
 * <p>Valida formati, limiti numerici e assenza di incongruenze in bozza e verifica la completezza
 * di tutte le sezioni al momento dell'invio definitivo, impedendo l'inserimento di dati identificativi
 * degli assistiti nelle note (QS-03).
 *
 * <p>Luogo e data di nascita non si chiedono: si ricavano dal codice fiscale quando servono (#174).
 */
public record OperatorSheetContent(
        String firstName,
        String lastName,
        String taxCode,
        OperatorEmploymentType operatorType,
        OperatorContractType contractType,
        OperatorContractLevel contractLevel,
        BigDecimal hourlyGrossCost,
        BigDecimal hoursWorked,
        Integer assistedHouseholdsCount,
        Integer totalBeneficiariesCount,
        Integer directAccessCount,
        Map<RecipientCategory, Integer> categoryCounts,
        Set<ServiceNetworkNode> networkNodes,
        String serviceNetworkNotes,
        boolean signatureAccepted,
        String signatureName) {

    public static final int MAX_NAME_LENGTH = 100;
    public static final int MAX_NOTES_LENGTH = 2000;
    public static final int MAX_SIGNATURE_LENGTH = 150;
    public static final BigDecimal MAX_HOURLY_COST = new BigDecimal("10000.00");
    public static final BigDecimal MAX_HOURS_WORKED = new BigDecimal("2500.00");

    public OperatorSheetContent {
        firstName = trimToNull(firstName);
        lastName = trimToNull(lastName);
        taxCode = normalizeTaxCode(taxCode);
        hourlyGrossCost = normalizeDecimal(hourlyGrossCost, MAX_HOURLY_COST, "Il costo orario lordo");
        hoursWorked = normalizeDecimal(hoursWorked, MAX_HOURS_WORKED, "Le ore prestate");
        categoryCounts = normalizeCategoryCounts(categoryCounts);
        networkNodes = networkNodes == null || networkNodes.isEmpty()
                ? Set.of()
                : Collections.unmodifiableSet(EnumSet.copyOf(networkNodes));
        serviceNetworkNotes = trimToNull(serviceNetworkNotes);
        signatureName = trimToNull(signatureName);
    }

    /**
     * Valida i formati e i limiti dei campi eventualmente presenti per il salvataggio in bozza.
     *
     * @param today data corrente (i controlli della bozza non la usano: resta per simmetria con l'invio)
     */
    public void validateForDraft(LocalDate today) {
        Objects.requireNonNull(today, "La data corrente è obbligatoria");
        checkLength(firstName, MAX_NAME_LENGTH, "Il nome");
        checkLength(lastName, MAX_NAME_LENGTH, "Il cognome");
        if (taxCode != null && !ItalianTaxCodeDetector.matchesSyntax(taxCode)) {
            throw new IllegalArgumentException(
                    "Il codice fiscale deve avere 16 caratteri alfanumerici nel formato standard (es. RSSMRA85M01F839S).");
        }
        checkRange(hourlyGrossCost, MAX_HOURLY_COST, "Il costo orario lordo");
        checkRange(hoursWorked, MAX_HOURS_WORKED, "Le ore prestate");
        checkNonNegativeCount(assistedHouseholdsCount, "Il numero di nuclei familiari");
        checkNonNegativeCount(totalBeneficiariesCount, "Il totale dei destinatari finali");
        checkNonNegativeCount(directAccessCount, "Il numero di accessi diretti");
        if (directAccessCount != null && totalBeneficiariesCount != null
                && directAccessCount > totalBeneficiariesCount) {
            throw new IllegalArgumentException(
                    "Gli accessi diretti senza richiesta PICUS non possono superare il totale dei destinatari finali.");
        }
        if (assistedHouseholdsCount != null && totalBeneficiariesCount != null
                && assistedHouseholdsCount > totalBeneficiariesCount) {
            throw new IllegalArgumentException(
                    "Il numero di nuclei familiari assistiti non può superare il totale dei destinatari finali.");
        }
        for (Map.Entry<RecipientCategory, Integer> entry : categoryCounts.entrySet()) {
            checkNonNegativeCount(entry.getValue(), "Il conteggio per " + entry.getKey().getLabel());
        }
        if (networkNodes.contains(ServiceNetworkNode.NESSUN_RACCORDO) && networkNodes.size() > 1) {
            throw new IllegalArgumentException(
                    "Non è possibile selezionare «Nessun raccordo esterno attivato nel trimestre» insieme ad altri nodi della rete.");
        }
        checkLength(serviceNetworkNotes, MAX_NOTES_LENGTH, "Le note sulla rete dei servizi");
        checkNoPersonalDataInNotes(serviceNetworkNotes);
        checkLength(signatureName, MAX_SIGNATURE_LENGTH, "La firma dell'operatore");
    }

    /**
     * Valida tutte le sezioni obbligatorie e la firma per l'invio definitivo al Banco (US-15 AC 1, AC 4).
     *
     * @param today data corrente
     * @param birthDataReferenceDate data stabile della scheda (fine del trimestre) con cui si ricava dal codice
     *                               fiscale il secolo dell'anno di nascita
     */
    public void validateForSubmit(LocalDate today, LocalDate birthDataReferenceDate) {
        validateForDraft(today);
        requireNonBlank(firstName, "Il nome è obbligatorio per inviare la scheda.");
        requireNonBlank(lastName, "Il cognome è obbligatorio per inviare la scheda.");
        requireNonBlank(taxCode, "Il codice fiscale è obbligatorio per inviare la scheda.");
        requireTaxCodeWithBirthData(taxCode, birthDataReferenceDate);
        if (operatorType == null) {
            throw new IllegalArgumentException("La tipologia di operatore è obbligatoria per inviare la scheda.");
        }
        if (contractType == null) {
            throw new IllegalArgumentException("La tipologia contrattuale è obbligatoria per inviare la scheda.");
        }
        if (contractLevel == null) {
            throw new IllegalArgumentException("L'area o livello è obbligatoria per inviare la scheda.");
        }
        if (hourlyGrossCost == null) {
            throw new IllegalArgumentException("Il costo orario lordo è obbligatorio per inviare la scheda.");
        }
        if (hoursWorked == null) {
            throw new IllegalArgumentException("Le ore prestate nel trimestre sono obbligatorie per inviare la scheda.");
        }
        if (assistedHouseholdsCount == null) {
            throw new IllegalArgumentException("Il numero di nuclei familiari è obbligatorio per inviare la scheda.");
        }
        if (totalBeneficiariesCount == null) {
            throw new IllegalArgumentException("Il totale dei destinatari finali è obbligatorio per inviare la scheda.");
        }
        if (directAccessCount == null) {
            throw new IllegalArgumentException(
                    "Indica il numero di persone con accesso diretto senza richiesta PICUS (anche 0).");
        }
        for (Map.Entry<RecipientCategory, Integer> entry : categoryCounts.entrySet()) {
            boolean households = entry.getKey().getGroup() == RecipientCategory.Group.NUCLEI;
            int limit = households ? assistedHouseholdsCount : totalBeneficiariesCount;
            if (entry.getValue() > limit) {
                throw new IllegalArgumentException(
                        "Il conteggio della categoria «" + entry.getKey().getLabel() + "» non può superare "
                                + (households ? "il numero dei nuclei familiari incontrati."
                                        : "il totale dei destinatari finali."));
            }
        }
        requireGroupMatchesTotal(RecipientCategory.Group.GENERE, "Donne + Uomini");
        requireGroupMatchesTotal(RecipientCategory.Group.ETA, "La somma delle quattro fasce d'età");
        if (networkNodes.isEmpty() && serviceNetworkNotes == null) {
            throw new IllegalArgumentException(
                    "Indica almeno un nodo della rete dei servizi o descrivi i raccordi territoriali attivati.");
        }
        if (!signatureAccepted || signatureName == null) {
            throw new IllegalArgumentException(
                    "Per inviare la scheda è necessario accettare la dichiarazione e inserire la firma dell'operatore.");
        }
    }

    /**
     * Somma dei conteggi delle categorie del gruppo indicato (0 per le categorie non compilate).
     *
     * @param group gruppo di categorie
     * @return somma dei conteggi
     */
    public int sumOf(RecipientCategory.Group group) {
        return categoryCounts.entrySet().stream()
                .filter(entry -> entry.getKey().getGroup() == group)
                .mapToInt(Map.Entry::getValue)
                .sum();
    }

    /** Scheda ufficiale (#221): Genere ed Età ripartiscono i destinatari finali, quindi la somma deve coincidere. */
    private void requireGroupMatchesTotal(RecipientCategory.Group group, String subject) {
        int sum = sumOf(group);
        if (sum != totalBeneficiariesCount) {
            throw new IllegalArgumentException(subject + " (" + sum + ") deve essere uguale al totale dei destinatari "
                    + "finali (" + totalBeneficiariesCount + ").");
        }
    }

    /**
     * Controlla che il codice fiscale abbia il carattere di controllo corretto e contenga una data di nascita
     * esistente e plausibile, perché luogo e data di nascita si ricavano da lì (#174). Così i codici da cui il
     * secolo non si stabilisce sono fermati all'invio e non arrivano alle pagine del Banco.
     *
     * @param taxCode codice fiscale con formato già verificato
     * @param referenceDate data stabile della scheda (fine del trimestre)
     */
    public static void requireTaxCodeWithBirthData(String taxCode, LocalDate referenceDate) {
        if (!ItalianTaxCodeDetector.isValidFiscalCode(taxCode)) {
            throw new IllegalArgumentException(
                    "Il codice fiscale non è corretto: controlla i caratteri, l'ultimo è un carattere di controllo.");
        }
        if (TaxCodeBirthData.from(taxCode, referenceDate).isEmpty()) {
            throw new IllegalArgumentException("Dal codice fiscale non si ricava una data di nascita valida, con età "
                    + "tra " + TaxCodeBirthData.MIN_AGE_YEARS + " e " + TaxCodeBirthData.MAX_AGE_YEARS
                    + " anni alla fine del trimestre: controlla i caratteri.");
        }
    }

    private static void checkNoPersonalDataInNotes(String notes) {
        if (notes == null) {
            return;
        }
        if (ItalianTaxCodeDetector.containsPossibleFiscalCode(notes) || EmailAddressDetector.containsEmailAddress(notes)) {
            throw new IllegalArgumentException(
                    "Le note sulla rete dei servizi non possono contenere codici fiscali, email o altri dati identificativi degli assistiti (QS-03).");
        }
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String normalizeTaxCode(String value) {
        String trimmed = trimToNull(value);
        return trimmed == null ? null : trimmed.toUpperCase(Locale.ROOT);
    }

    private static BigDecimal normalizeDecimal(BigDecimal value, BigDecimal max, String label) {
        if (value == null) {
            return null;
        }
        checkRange(value, max, label);
        BigDecimal stripped = value.stripTrailingZeros();
        if (stripped.scale() > 2) {
            throw new IllegalArgumentException(label + " può avere al massimo due cifre decimali.");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static Map<RecipientCategory, Integer> normalizeCategoryCounts(Map<RecipientCategory, Integer> raw) {
        if (raw == null || raw.isEmpty()) {
            return Map.of();
        }
        EnumMap<RecipientCategory, Integer> normalized = new EnumMap<>(RecipientCategory.class);
        for (Map.Entry<RecipientCategory, Integer> entry : raw.entrySet()) {
            RecipientCategory category = Objects.requireNonNull(entry.getKey(), "La categoria è obbligatoria");
            int count = entry.getValue() == null ? 0 : entry.getValue();
            if (count < 0 || count > SectionOneEntry.MAX_COUNT) {
                throw new IllegalArgumentException(
                        "Il conteggio per " + category.getLabel() + " deve essere compreso tra 0 e "
                                + SectionOneEntry.MAX_COUNT + ".");
            }
            if (count > 0) {
                normalized.put(category, count);
            }
        }
        return Collections.unmodifiableMap(normalized);
    }

    private static void checkLength(String value, int max, String label) {
        if (value != null && value.length() > max) {
            throw new IllegalArgumentException(label + " non può superare " + max + " caratteri.");
        }
    }

    private static void checkRange(BigDecimal value, BigDecimal max, String label) {
        if (value != null && (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(max) > 0)) {
            throw new IllegalArgumentException(label + " deve essere compreso tra 0 e " + max.toPlainString() + ".");
        }
    }

    private static void checkNonNegativeCount(Integer value, String label) {
        if (value != null && (value < 0 || value > SectionOneEntry.MAX_COUNT)) {
            throw new IllegalArgumentException(
                    label + " deve essere compreso tra 0 e " + SectionOneEntry.MAX_COUNT + ".");
        }
    }

    private static void requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }
}