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
import java.time.Instant;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Dichiarazione trimestrale dei dati quantitativi di Sezione 1 per una singola OPT (US-21, ADR-011).
 *
 * <p>Ciclo di vita: {@code DRAFT} (bozza modificabile) → {@code SUBMITTED} (consegna definitiva e immutabile).
 * Un vincolo univoco garantisce al più una dichiarazione per coppia {@code (organizationId, quarter)}.
 * Nessun dato identificativo degli assistiti è registrato (QS-03).
 */
@Entity
@Table(
        name = "section_one_reports",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_section_one_org_quarter",
                columnNames = {"organization_id", "report_year", "quarter_number"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SectionOneReport {

    @Id
    private UUID id;

    @Column(name = "organization_id", nullable = false, updatable = false)
    private UUID organizationId;

    @Embedded
    private ReportingQuarter quarter;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SubmissionStatus status;

    @ElementCollection
    @CollectionTable(
            name = "section_one_entries",
            joinColumns = @JoinColumn(name = "report_id"),
            uniqueConstraints = @UniqueConstraint(
                    name = "uk_section_one_entry",
                    columnNames = {"report_id", "measure_id", "category"}))
    private Set<SectionOneEntry> entries = new HashSet<>();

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

    private SectionOneReport(
            UUID id,
            UUID organizationId,
            ReportingQuarter quarter,
            SubmissionStatus status,
            Set<SectionOneEntry> entries,
            UUID actorAccountId,
            Instant now) {
        this.id = Objects.requireNonNull(id, "L'identificativo è obbligatorio");
        this.organizationId = Objects.requireNonNull(organizationId, "L'organizzazione è obbligatoria");
        this.quarter = Objects.requireNonNull(quarter, "Il trimestre è obbligatorio");
        this.status = Objects.requireNonNull(status, "Lo stato è obbligatorio");
        this.entries = new HashSet<>(entries);
        this.updatedByAccountId = Objects.requireNonNull(actorAccountId, "L'autore è obbligatorio");
        this.updatedAt = Objects.requireNonNull(now, "L'istante è obbligatorio");
    }

    /**
     * Crea una nuova dichiarazione in stato {@link SubmissionStatus#DRAFT}.
     *
     * @param organizationId identificativo dell'OPT proprietaria
     * @param quarter trimestre di riferimento
     * @param counts mappa dei conteggi per coppia (misura, categoria); i valori {@code null} (celle vuote) non vengono salvati, mentre gli zeri espliciti restano in bozza
     * @param actorAccountId account dell'operatore OPT
     * @param now istante corrente
     * @return nuova bozza
     */
    public static SectionOneReport draft(
            UUID organizationId,
            ReportingQuarter quarter,
            Map<MeasureCategoryKey, Integer> counts,
            UUID actorAccountId,
            Instant now) {
        return new SectionOneReport(
                UUID.randomUUID(),
                organizationId,
                quarter,
                SubmissionStatus.DRAFT,
                toDraftEntries(counts),
                actorAccountId,
                now);
    }

    /**
     * Aggiorna i conteggi di una dichiarazione ancora in stato {@link SubmissionStatus#DRAFT}.
     *
     * @param counts nuovi conteggi per (misura, categoria); i valori {@code null} restano vuoti, gli zeri espliciti sono conservati
     * @param actorAccountId account dell'operatore OPT
     * @param now istante corrente
     * @throws IllegalStateException se la dichiarazione è già stata inviata
     */
    public void updateDraft(Map<MeasureCategoryKey, Integer> counts, UUID actorAccountId, Instant now) {
        if (isSubmitted()) {
            throw new IllegalStateException("I dati quantitativi di questo trimestre sono già stati inviati.");
        }
        Objects.requireNonNull(actorAccountId, "L'autore è obbligatorio");
        Objects.requireNonNull(now, "L'istante è obbligatorio");
        Set<SectionOneEntry> nextEntries = toDraftEntries(counts);
        this.entries.clear();
        this.entries.addAll(nextEntries);
        this.updatedByAccountId = actorAccountId;
        this.updatedAt = now;
    }

    /**
     * Conferma definitivamente i conteggi passando da {@link SubmissionStatus#DRAFT} a {@link SubmissionStatus#SUBMITTED}.
     * Un nuovo invio con gli stessi conteggi è idempotente (conserva data, autore e dati originali);
     * un tentativo con conteggi diversi viene rifiutato esplicitamente senza sovrascrivere nulla.
     *
     * @param counts conteggi da confermare
     * @param actorAccountId account dell'operatore OPT
     * @param now istante di invio
     * @return {@code true} se questo invio ha effettuato la transizione, {@code false} se era già inviata con gli stessi dati
     * @throws IllegalStateException se la dichiarazione è già stata inviata e i conteggi proposti differiscono
     * @throws IllegalArgumentException se per una misura più gruppi di partizione compilati hanno totali diversi
     */
    public boolean submit(Map<MeasureCategoryKey, Integer> counts, UUID actorAccountId, Instant now) {
        return submit(counts, actorAccountId, now, null);
    }

    /**
     * Conferma definitivamente i conteggi verificando che, per ciascuna misura in cui siano compilati
     * più gruppi che ripartiscono i destinatari ({@link RecipientCategory.Group#isPartitionOfRecipients()}),
     * i relativi totali coincidano.
     *
     * @param counts conteggi da confermare
     * @param actorAccountId account dell'operatore OPT
     * @param now istante di invio
     * @param measureLabelResolver risolutore facoltativo del nome della misura per messaggi di errore leggibili
     * @return {@code true} se questo invio ha effettuato la transizione, {@code false} se era già inviata con gli stessi dati
     * @throws IllegalStateException se la dichiarazione è già stata inviata e i conteggi proposti differiscono
     * @throws IllegalArgumentException se per una misura più gruppi di partizione compilati hanno totali diversi
     */
    public boolean submit(
            Map<MeasureCategoryKey, Integer> counts,
            UUID actorAccountId,
            Instant now,
            Function<UUID, String> measureLabelResolver) {
        Objects.requireNonNull(actorAccountId, "L'autore è obbligatorio");
        Objects.requireNonNull(now, "L'istante è obbligatorio");
        Set<SectionOneEntry> nextEntries = toPositiveEntries(counts);
        if (isSubmitted()) {
            if (isSubmittedWith(counts)) {
                return false;
            }
            throw new IllegalStateException(
                    "La consegna dei dati quantitativi di questo trimestre è già stata inviata e non può essere modificata. "
                            + "I nuovi conteggi non sono stati salvati.");
        }
        validatePartitionConsistency(counts, measureLabelResolver);
        this.entries.clear();
        this.entries.addAll(nextEntries);
        this.status = SubmissionStatus.SUBMITTED;
        this.updatedByAccountId = actorAccountId;
        this.updatedAt = now;
        this.submittedByAccountId = actorAccountId;
        this.submittedAt = now;
        return true;
    }

    /**
     * Dice se la consegna è già inviata con questi conteggi: un nuovo invio uguale non cambierebbe nulla. Gli zeri e
     * i campi vuoti non contano, perché la consegna inviata conserva solo i conteggi positivi.
     *
     * @param counts conteggi proposti
     * @return {@code true} se la consegna è inviata e i conteggi positivi coincidono con quelli salvati
     */
    public boolean isSubmittedWith(Map<MeasureCategoryKey, Integer> counts) {
        return isSubmitted() && this.entries.equals(toPositiveEntries(counts));
    }

    /**
     * Legge i conteggi proposti, non le voci salvate: uno zero esplicito non diventa una voce ma rende compilato il
     * suo gruppo (Donne = 0 e Uomini = 0 danno Genere = 0), mentre un valore {@code null} lo lascia vuoto.
     */
    private static void validatePartitionConsistency(
            Map<MeasureCategoryKey, Integer> counts,
            Function<UUID, String> measureLabelResolver) {
        Map<UUID, EnumMap<RecipientCategory.Group, Integer>> partitionSumsByMeasure = new HashMap<>();
        for (Map.Entry<MeasureCategoryKey, Integer> item : counts.entrySet()) {
            RecipientCategory.Group group = item.getKey().category().getGroup();
            if (item.getValue() == null || !group.isPartitionOfRecipients()) {
                continue;
            }
            partitionSumsByMeasure
                    .computeIfAbsent(item.getKey().measureId(), ignored -> new EnumMap<>(RecipientCategory.Group.class))
                    .merge(group, item.getValue(), Integer::sum);
        }

        partitionSumsByMeasure.entrySet().stream()
                .sorted(Comparator.comparing(
                        e -> resolveSortKey(e.getKey(), measureLabelResolver),
                        String.CASE_INSENSITIVE_ORDER))
                .forEach(entry -> {
                    EnumMap<RecipientCategory.Group, Integer> sums = entry.getValue();
                    if (sums.size() > 1 && sums.values().stream().distinct().count() > 1) {
                        String details = sums.entrySet().stream()
                                .map(e -> e.getKey().getLabel() + " = " + e.getValue())
                                .collect(Collectors.joining(", "));
                        String measureLabel = resolveMeasureLabel(entry.getKey(), measureLabelResolver);
                        if (measureLabel != null) {
                            throw new IllegalArgumentException("Per la misura «" + measureLabel
                                    + "»: i gruppi che ripartiscono i destinatari devono avere lo stesso totale ("
                                    + details + ").");
                        }
                        throw new IllegalArgumentException(
                                "I gruppi che ripartiscono i destinatari devono avere lo stesso totale ("
                                        + details + ").");
                    }
                });
    }

    private static String resolveMeasureLabel(UUID measureId, Function<UUID, String> resolver) {
        if (resolver == null) {
            return null;
        }
        String label = resolver.apply(measureId);
        return label == null || label.isBlank() ? null : label;
    }

    private static String resolveSortKey(UUID measureId, Function<UUID, String> resolver) {
        String label = resolveMeasureLabel(measureId, resolver);
        return label != null ? label : measureId.toString();
    }

    /**
     * Dice se la dichiarazione è già stata inviata definitivamente.
     *
     * @return {@code true} se in stato {@link SubmissionStatus#SUBMITTED}
     */
    public boolean isSubmitted() {
        return status == SubmissionStatus.SUBMITTED;
    }

    /**
     * Indica se l'invio definitivo è avvenuto dopo la scadenza indicativa del trimestre (fuso Europe/Rome).
     *
     * @param graceDays giorni di tolleranza dopo la fine del trimestre
     * @return {@code true} se inviata oltre la scadenza
     */
    public boolean isSubmittedLate(int graceDays) {
        if (!isSubmitted() || submittedAt == null) {
            return false;
        }
        return submittedAt.atZone(ZoneId.of("Europe/Rome")).toLocalDate()
                .isAfter(quarter.submissionDeadline(graceDays));
    }

    /**
     * Restituisce una copia non modificabile delle voci salvate.
     *
     * @return insieme immutabile delle voci
     */
    public Set<SectionOneEntry> getEntries() {
        return Set.copyOf(entries);
    }

    /**
     * Restituisce il conteggio salvato per una coppia (misura, categoria), oppure {@code 0} se assente.
     *
     * @param measureId identificativo della misura
     * @param category categoria della Sezione 1
     * @return conteggio salvato o {@code 0}
     */
    public int countFor(UUID measureId, RecipientCategory category) {
        if (measureId == null || category == null) {
            return 0;
        }
        for (SectionOneEntry entry : entries) {
            if (entry.getMeasureId().equals(measureId) && entry.getCategory() == category) {
                return entry.getPeopleCount();
            }
        }
        return 0;
    }

    private static Set<SectionOneEntry> toDraftEntries(Map<MeasureCategoryKey, Integer> counts) {
        return toEntries(counts, true);
    }

    private static Set<SectionOneEntry> toPositiveEntries(Map<MeasureCategoryKey, Integer> counts) {
        return toEntries(counts, false);
    }

    private static Set<SectionOneEntry> toEntries(Map<MeasureCategoryKey, Integer> counts, boolean keepZeroes) {
        Objects.requireNonNull(counts, "I conteggi sono obbligatori");
        Set<SectionOneEntry> result = new HashSet<>();
        for (Map.Entry<MeasureCategoryKey, Integer> item : counts.entrySet()) {
            MeasureCategoryKey key = Objects.requireNonNull(item.getKey(), "Chiave misura/categoria obbligatoria");
            Integer rawValue = item.getValue();
            if (rawValue == null) {
                continue;
            }
            int value = rawValue;
            if (value < 0 || value > SectionOneEntry.MAX_COUNT) {
                throw new IllegalArgumentException(
                        "Il conteggio deve essere compreso tra 0 e " + SectionOneEntry.MAX_COUNT + ".");
            }
            if (value > 0 || keepZeroes) {
                result.add(new SectionOneEntry(key.measureId(), key.category(), value));
            }
        }
        return result;
    }

    /** Chiave composita (misura, categoria) per l'aggiornamento dei conteggi. */
    public record MeasureCategoryKey(UUID measureId, RecipientCategory category) {

        public MeasureCategoryKey {
            Objects.requireNonNull(measureId, "La misura è obbligatoria");
            Objects.requireNonNull(category, "La categoria è obbligatoria");
        }
    }
}
