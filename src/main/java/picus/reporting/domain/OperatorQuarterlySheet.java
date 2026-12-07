package picus.reporting.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import picus.shared.domain.ItalianTaxCodeDetector;

/**
 * Scheda di monitoraggio trimestrale compilata da un Operatore pagato dal Banco (US-15, ADR-011).
 *
 * <p>Ciclo di vita: {@code DRAFT} (bozza privata modificabile dall'operatore) → {@code SUBMITTED}
 * (consegna definitiva, firmata e immutabile consultabile dal Banco). Un vincolo univoco garantisce
 * al più una scheda per coppia {@code (operatorAccountId, quarter)}.
 *
 * <p>I dati anagrafici e contrattuali appartengono esclusivamente all'operatore titolare e al Banco
 * (US-16, QS-04); per i destinatari vengono salvati solo conteggi aggregati senza dati identificativi
 * (QS-03).
 */
@Entity
@Table(
        name = "operator_quarterly_sheets",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_op_quarterly_sheet_acc_qtr",
                columnNames = {"operator_account_id", "report_year", "quarter_number"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OperatorQuarterlySheet {

    private static final ZoneId ROME_ZONE = ZoneId.of("Europe/Rome");
    private static final LocalDate MIN_BIRTH_DATE = LocalDate.of(1900, 1, 1);

    @Id
    private UUID id;

    @Column(name = "operator_account_id", nullable = false, updatable = false)
    private UUID operatorAccountId;

    @Embedded
    private ReportingQuarter quarter;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SubmissionStatus status;

    @Column(name = "first_name", length = OperatorSheetContent.MAX_NAME_LENGTH)
    private String firstName;

    @Column(name = "last_name", length = OperatorSheetContent.MAX_NAME_LENGTH)
    private String lastName;

    @Column(name = "birth_place", length = OperatorSheetContent.MAX_PLACE_LENGTH)
    private String birthPlace;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Column(name = "tax_code", length = 16)
    private String taxCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "operator_employment_type", length = 30)
    private OperatorEmploymentType operatorType;

    @Enumerated(EnumType.STRING)
    @Column(name = "contract_type", length = 30)
    private OperatorContractType contractType;

    @Enumerated(EnumType.STRING)
    @Column(name = "contract_level", length = 30)
    private OperatorContractLevel contractLevel;

    @Column(name = "hourly_gross_cost", precision = 10, scale = 2)
    private BigDecimal hourlyGrossCost;

    @Column(name = "hours_worked", precision = 7, scale = 2)
    private BigDecimal hoursWorked;

    @Column(name = "assisted_households_count")
    private Integer assistedHouseholdsCount;

    @Column(name = "total_beneficiaries_count")
    private Integer totalBeneficiariesCount;

    @Column(name = "direct_access_count")
    private Integer directAccessCount;

    @Column(name = "anonymized", nullable = false)
    private boolean anonymized;

    @ElementCollection
    @CollectionTable(
            name = "operator_quarterly_sheet_categories",
            joinColumns = @JoinColumn(name = "sheet_id"),
            uniqueConstraints = @UniqueConstraint(
                    name = "uk_op_sheet_category",
                    columnNames = {"sheet_id", "category"}))
    private Set<OperatorSheetCategoryEntry> categoryEntries = new HashSet<>();

    @ElementCollection
    @CollectionTable(
            name = "operator_quarterly_sheet_network_nodes",
            joinColumns = @JoinColumn(name = "sheet_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "network_node", nullable = false, length = 50)
    private Set<ServiceNetworkNode> networkNodes = new HashSet<>();

    @Column(name = "service_network_notes", length = OperatorSheetContent.MAX_NOTES_LENGTH)
    private String serviceNetworkNotes;

    @Column(name = "signature_accepted", nullable = false)
    private boolean signatureAccepted;

    @Column(name = "signature_name", length = OperatorSheetContent.MAX_SIGNATURE_LENGTH)
    private String signatureName;

    @Column(name = "signed_at")
    private Instant signedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "updated_by_account_id", nullable = false)
    private UUID updatedByAccountId;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "submitted_by_account_id")
    private UUID submittedByAccountId;

    @Version
    private long version;

    private OperatorQuarterlySheet(
            UUID id,
            UUID operatorAccountId,
            ReportingQuarter quarter,
            SubmissionStatus status,
            OperatorSheetContent content,
            UUID actorAccountId,
            Instant now) {
        this.id = Objects.requireNonNull(id, "L'identificativo è obbligatorio");
        this.operatorAccountId = Objects.requireNonNull(operatorAccountId, "L'operatore è obbligatorio");
        this.quarter = Objects.requireNonNull(quarter, "Il trimestre è obbligatorio");
        this.status = Objects.requireNonNull(status, "Lo stato è obbligatorio");
        applyContent(content);
        this.updatedByAccountId = Objects.requireNonNull(actorAccountId, "L'autore è obbligatorio");
        this.updatedAt = Objects.requireNonNull(now, "L'istante è obbligatorio");
    }

    /**
     * Crea una nuova scheda trimestrale in stato {@link SubmissionStatus#DRAFT}.
     *
     * @param operatorAccountId account dell'operatore pagato dal Banco
     * @param quarter trimestre di riferimento
     * @param content contenuto compilato
     * @param actorAccountId account che esegue il salvataggio
     * @param now istante corrente
     * @param today data corrente per la validazione della data di nascita
     * @return nuova bozza
     */
    public static OperatorQuarterlySheet draft(
            UUID operatorAccountId,
            ReportingQuarter quarter,
            OperatorSheetContent content,
            UUID actorAccountId,
            Instant now,
            LocalDate today) {
        Objects.requireNonNull(content, "Il contenuto della scheda è obbligatorio");
        content.validateForDraft(today);
        return new OperatorQuarterlySheet(
                UUID.randomUUID(),
                operatorAccountId,
                quarter,
                SubmissionStatus.DRAFT,
                content,
                actorAccountId,
                now);
    }

    /**
     * Aggiorna i campi di una scheda ancora in stato {@link SubmissionStatus#DRAFT}.
     *
     * @param content nuovi dati della scheda
     * @param actorAccountId account che esegue la modifica
     * @param now istante corrente
     * @param today data corrente per la validazione della data di nascita
     * @throws IllegalStateException se la scheda è già stata inviata
     */
    public void updateDraft(OperatorSheetContent content, UUID actorAccountId, Instant now, LocalDate today) {
        if (isSubmitted()) {
            throw new IllegalStateException("La scheda trimestrale per questo trimestre è già stata inviata.");
        }
        Objects.requireNonNull(content, "Il contenuto della scheda è obbligatorio");
        Objects.requireNonNull(actorAccountId, "L'autore è obbligatorio");
        Objects.requireNonNull(now, "L'istante è obbligatorio");
        content.validateForDraft(today);
        applyContent(content);
        this.updatedByAccountId = actorAccountId;
        this.updatedAt = now;
    }

    /**
     * Firma e invia definitivamente la scheda passando da {@link SubmissionStatus#DRAFT} a {@link SubmissionStatus#SUBMITTED}.
     *
     * <p>Un nuovo invio con gli stessi identici dati è idempotente (conserva data, firma e autore originali);
     * un tentativo con dati diversi viene rifiutato esplicitamente senza sovrascrivere nulla.
     *
     * @param content contenuto completo da confermare
     * @param actorAccountId account dell'operatore
     * @param now istante di invio
     * @param today data corrente per la validazione della data di nascita
     * @return {@code true} se l'invio ha effettuato la transizione, {@code false} se era già inviata con gli stessi dati
     * @throws IllegalStateException se la scheda è già stata inviata con dati diversi
     */
    public boolean submit(OperatorSheetContent content, UUID actorAccountId, Instant now, LocalDate today) {
        Objects.requireNonNull(content, "Il contenuto della scheda è obbligatorio");
        Objects.requireNonNull(actorAccountId, "L'autore è obbligatorio");
        Objects.requireNonNull(now, "L'istante è obbligatorio");
        content.validateForSubmit(today);
        if (isSubmitted()) {
            if (matchesContent(content)) {
                return false;
            }
            throw new IllegalStateException(
                    "La scheda trimestrale per questo trimestre è già stata inviata e non può essere modificata. "
                            + "I nuovi dati non sono stati salvati.");
        }
        applyContent(content);
        this.status = SubmissionStatus.SUBMITTED;
        this.signedAt = now;
        this.updatedByAccountId = actorAccountId;
        this.updatedAt = now;
        this.submittedByAccountId = actorAccountId;
        this.submittedAt = now;
        return true;
    }

    /**
     * Rettifica i soli dati anagrafici dell'operatore su una scheda già in stato {@link SubmissionStatus#SUBMITTED}
     * su istanza dell'interessato (art. 16 GDPR, #175), lasciando inalterati trimestre, stato, firma e conteggi.
     *
     * @param firstName nome rettificato
     * @param lastName cognome rettificato
     * @param birthPlace luogo di nascita rettificato
     * @param birthDate data di nascita rettificata
     * @param taxCode codice fiscale rettificato
     * @param actorAccountId account dell'operatore del Banco che esegue la rettifica
     * @param now istante corrente
     * @param today data corrente per la validazione della data di nascita
     */
    public void rectifyPersonalData(
            String firstName,
            String lastName,
            String birthPlace,
            LocalDate birthDate,
            String taxCode,
            UUID actorAccountId,
            Instant now,
            LocalDate today) {
        if (!isSubmitted()) {
            throw new IllegalStateException("La rettifica lato Banco è consentita solo sulle schede già inviate.");
        }
        if (isAnonymized()) {
            throw new IllegalStateException(
                    "La scheda trimestrale è stata anonimizzata e non può più essere rettificata.");
        }
        Objects.requireNonNull(actorAccountId, "L'autore è obbligatorio");
        Objects.requireNonNull(now, "L'istante è obbligatorio");
        Objects.requireNonNull(today, "La data corrente è obbligatoria");

        String cleanFirstName = requireTrimmed(firstName, OperatorSheetContent.MAX_NAME_LENGTH, "Il nome");
        String cleanLastName = requireTrimmed(lastName, OperatorSheetContent.MAX_NAME_LENGTH, "Il cognome");
        String cleanBirthPlace = requireTrimmed(birthPlace, OperatorSheetContent.MAX_PLACE_LENGTH, "Il luogo di nascita");
        if (birthDate == null || birthDate.isBefore(MIN_BIRTH_DATE) || !birthDate.isBefore(today)) {
            throw new IllegalArgumentException(
                    "La data di nascita deve essere compresa tra il 01/01/1900 e una data precedente a oggi.");
        }
        String cleanTaxCode = taxCode == null ? null : taxCode.trim().toUpperCase(Locale.ROOT);
        if (cleanTaxCode == null || !ItalianTaxCodeDetector.matchesSyntax(cleanTaxCode)) {
            throw new IllegalArgumentException(
                    "Il codice fiscale deve avere 16 caratteri alfanumerici nel formato standard (es. RSSMRA85M01F839K).");
        }

        this.firstName = cleanFirstName;
        this.lastName = cleanLastName;
        this.birthPlace = cleanBirthPlace;
        this.birthDate = birthDate;
        this.taxCode = cleanTaxCode;
        this.updatedByAccountId = actorAccountId;
        this.updatedAt = now;
    }

    /**
     * Rimuove i dati anagrafici e le note personali dalla scheda già inviata (art. 17.3.b GDPR, #175),
     * mantenendo intatti trimestre, stato, monte ore e conteggi aggregati per la rendicontazione.
     *
     * @param actorAccountId account che esegue l'anonimizzazione
     * @param now istante corrente
     */
    public void anonymizePersonalData(UUID actorAccountId, Instant now) {
        this.firstName = null;
        this.lastName = null;
        this.birthPlace = null;
        this.birthDate = null;
        this.taxCode = null;
        this.serviceNetworkNotes = null;
        this.signatureName = null;
        this.anonymized = true;
        this.updatedByAccountId = Objects.requireNonNull(actorAccountId, "L'autore è obbligatorio");
        this.updatedAt = Objects.requireNonNull(now, "L'istante è obbligatorio");
    }

    /**
     * Dice se i dati anagrafici della scheda sono stati anonimizzati ex art. 17.3.b GDPR.
     *
     * @return {@code true} se la scheda è stata anonimizzata
     */
    public boolean isAnonymized() {
        return anonymized || (isSubmitted()
                && firstName == null
                && lastName == null
                && taxCode == null
                && signatureName == null);
    }

    /**
     * Dice se la scheda è già stata inviata definitivamente.
     *
     * @return {@code true} se in stato {@link SubmissionStatus#SUBMITTED}
     */
    public boolean isSubmitted() {
        return status == SubmissionStatus.SUBMITTED;
    }

    /**
     * Dice se la scheda inviata è arrivata dopo la scadenza di riferimento.
     *
     * @param graceDays giorni di tolleranza dopo la fine del trimestre
     * @return {@code true} se inviata oltre la scadenza
     */
    public boolean isSubmittedLate(int graceDays) {
        if (!isSubmitted() || submittedAt == null) {
            return false;
        }
        LocalDate submittedDate = submittedAt.atZone(ROME_ZONE).toLocalDate();
        return submittedDate.isAfter(quarter.submissionDeadline(graceDays));
    }

    /**
     * Restituisce una copia non modificabile delle voci per categoria.
     *
     * @return insieme immutabile delle voci
     */
    public Set<OperatorSheetCategoryEntry> getCategoryEntries() {
        return Set.copyOf(categoryEntries);
    }

    /**
     * Restituisce una copia non modificabile dei nodi della rete dei servizi selezionati.
     *
     * @return insieme immutabile dei nodi
     */
    public Set<ServiceNetworkNode> getNetworkNodes() {
        return networkNodes.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(networkNodes));
    }

    /**
     * Restituisce il conteggio salvato per la categoria indicata, oppure {@code 0} se assente.
     *
     * @param category categoria dei destinatari
     * @return conteggio salvato o {@code 0}
     */
    public int countFor(RecipientCategory category) {
        if (category == null) {
            return 0;
        }
        for (OperatorSheetCategoryEntry entry : categoryEntries) {
            if (entry.getCategory() == category) {
                return entry.getPeopleCount();
            }
        }
        return 0;
    }

    /**
     * Restituisce il costo lordo complessivo stimato (costo orario lordo × ore prestate), se entrambi valorizzati.
     *
     * @return importo totale stimato o {@code null}
     */
    public BigDecimal estimatedTotalGrossCost() {
        if (hourlyGrossCost == null || hoursWorked == null) {
            return null;
        }
        return hourlyGrossCost.multiply(hoursWorked).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Restituisce uno snapshot immutabile dei campi compilati.
     *
     * @return contenuto corrente della scheda
     */
    public OperatorSheetContent toContent() {
        Map<RecipientCategory, Integer> counts = new EnumMap<>(RecipientCategory.class);
        for (OperatorSheetCategoryEntry entry : categoryEntries) {
            counts.put(entry.getCategory(), entry.getPeopleCount());
        }
        return new OperatorSheetContent(
                firstName,
                lastName,
                birthPlace,
                birthDate,
                taxCode,
                operatorType,
                contractType,
                contractLevel,
                hourlyGrossCost,
                hoursWorked,
                assistedHouseholdsCount,
                totalBeneficiariesCount,
                directAccessCount,
                counts,
                getNetworkNodes(),
                serviceNetworkNotes,
                signatureAccepted,
                signatureName);
    }

    /**
     * Verifica se il contenuto salvato coincide con quello proposto (per l'idempotenza dell'invio).
     *
     * @param candidate contenuto da confrontare
     * @return {@code true} se tutti i campi coincidono
     */
    public boolean matchesContent(OperatorSheetContent candidate) {
        return contentMatches(toContent(), candidate);
    }

    /**
     * Confronta due contenuti della scheda secondo le regole di equivalenza del dominio
     * (indipendenti dalla scala dei campi decimali).
     *
     * @param left primo contenuto
     * @param right secondo contenuto
     * @return {@code true} se tutti i campi coincidono
     */
    public static boolean contentMatches(OperatorSheetContent left, OperatorSheetContent right) {
        if (left == null || right == null) {
            return false;
        }
        return Objects.equals(left.firstName(), right.firstName())
                && Objects.equals(left.lastName(), right.lastName())
                && Objects.equals(left.birthPlace(), right.birthPlace())
                && Objects.equals(left.birthDate(), right.birthDate())
                && Objects.equals(left.taxCode(), right.taxCode())
                && left.operatorType() == right.operatorType()
                && Objects.equals(left.contractType(), right.contractType())
                && Objects.equals(left.contractLevel(), right.contractLevel())
                && decimalsEqual(left.hourlyGrossCost(), right.hourlyGrossCost())
                && decimalsEqual(left.hoursWorked(), right.hoursWorked())
                && Objects.equals(left.assistedHouseholdsCount(), right.assistedHouseholdsCount())
                && Objects.equals(left.totalBeneficiariesCount(), right.totalBeneficiariesCount())
                && Objects.equals(left.directAccessCount(), right.directAccessCount())
                && Objects.equals(left.categoryCounts(), right.categoryCounts())
                && Objects.equals(left.networkNodes(), right.networkNodes())
                && Objects.equals(left.serviceNetworkNotes(), right.serviceNetworkNotes())
                && left.signatureAccepted() == right.signatureAccepted()
                && Objects.equals(left.signatureName(), right.signatureName());
    }

    private void applyContent(OperatorSheetContent content) {
        this.firstName = content.firstName();
        this.lastName = content.lastName();
        this.birthPlace = content.birthPlace();
        this.birthDate = content.birthDate();
        this.taxCode = content.taxCode();
        this.operatorType = content.operatorType();
        this.contractType = content.contractType();
        this.contractLevel = content.contractLevel();
        this.hourlyGrossCost = content.hourlyGrossCost();
        this.hoursWorked = content.hoursWorked();
        this.assistedHouseholdsCount = content.assistedHouseholdsCount();
        this.totalBeneficiariesCount = content.totalBeneficiariesCount();
        this.directAccessCount = content.directAccessCount();

        this.categoryEntries.clear();
        content.categoryCounts().forEach((category, count) -> {
            if (count != null && count > 0) {
                this.categoryEntries.add(new OperatorSheetCategoryEntry(category, count));
            }
        });

        this.networkNodes.clear();
        this.networkNodes.addAll(content.networkNodes());
        this.serviceNetworkNotes = content.serviceNetworkNotes();
        this.signatureAccepted = content.signatureAccepted();
        this.signatureName = content.signatureName();
    }

    private static boolean decimalsEqual(BigDecimal left, BigDecimal right) {
        if (left == null || right == null) {
            return left == null && right == null;
        }
        return left.compareTo(right) == 0;
    }

    private static String requireTrimmed(String value, int maxLength, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " è obbligatorio.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(label + " non può superare " + maxLength + " caratteri.");
        }
        return trimmed;
    }
}