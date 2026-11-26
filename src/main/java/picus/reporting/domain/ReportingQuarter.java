package picus.reporting.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Trimestre di rendicontazione (es. {@code 2026-Q4}), valore immutabile usato come chiave logica
 * per le consegne trimestrali di {@code reporting} (ADR-011).
 */
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReportingQuarter implements Comparable<ReportingQuarter> {

    private static final int MIN_YEAR = 2020;
    private static final int MAX_YEAR = 2100;
    private static final ZoneId ROME_ZONE = ZoneId.of("Europe/Rome");
    private static final Pattern CODE_PATTERN = Pattern.compile("^(\\d{4})-[qQ]([1-4])$");

    @Column(name = "report_year", nullable = false)
    private int reportYear;

    @Column(name = "quarter_number", nullable = false)
    private int quarterNumber;

    /**
     * Crea un trimestre verificando anno ({@value #MIN_YEAR}..{@value #MAX_YEAR}) e numero ({@code 1..4}).
     *
     * @param reportYear anno solare
     * @param quarterNumber trimestre da 1 a 4
     */
    public ReportingQuarter(int reportYear, int quarterNumber) {
        if (reportYear < MIN_YEAR || reportYear > MAX_YEAR) {
            throw new IllegalArgumentException("Anno di rendicontazione non valido: " + reportYear);
        }
        if (quarterNumber < 1 || quarterNumber > 4) {
            throw new IllegalArgumentException("Numero del trimestre non valido: " + quarterNumber);
        }
        this.reportYear = reportYear;
        this.quarterNumber = quarterNumber;
    }

    /**
     * Analizza una stringa nel formato {@code YYYY-Q#} (es. {@code 2026-Q4}).
     *
     * @param rawCode codice del trimestre
     * @return il trimestre corrispondente
     */
    public static ReportingQuarter parse(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            throw new IllegalArgumentException("Il trimestre è obbligatorio.");
        }
        Matcher matcher = CODE_PATTERN.matcher(rawCode.trim());
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Formato trimestre non valido: " + rawCode);
        }
        int year = Integer.parseInt(matcher.group(1));
        int quarter = Integer.parseInt(matcher.group(2));
        return new ReportingQuarter(year, quarter);
    }

    /**
     * Restituisce il trimestre a cui appartiene la data indicata.
     *
     * @param date data di riferimento
     * @return il trimestre corrispondente
     */
    public static ReportingQuarter of(LocalDate date) {
        Objects.requireNonNull(date, "La data è obbligatoria");
        int quarter = ((date.getMonthValue() - 1) / 3) + 1;
        return new ReportingQuarter(date.getYear(), quarter);
    }

    /**
     * Restituisce il trimestre corrente secondo il fuso orario italiano ({@code Europe/Rome}).
     *
     * @return trimestre corrente
     */
    public static ReportingQuarter current() {
        return of(LocalDate.now(ROME_ZONE));
    }

    /**
     * Restituisce il trimestre corrente nel fuso orario indicato.
     *
     * @param zoneId fuso orario
     * @return trimestre corrente
     */
    public static ReportingQuarter current(ZoneId zoneId) {
        Objects.requireNonNull(zoneId, "Il fuso orario è obbligatorio");
        return of(LocalDate.now(zoneId));
    }

    /**
     * Elenca {@code count} trimestri consecutivi in ordine decrescente a partire da {@code anchor}.
     *
     * @param anchor trimestre più recente
     * @param count numero di trimestri da generare
     * @return elenco ordinato dal più recente al meno recente
     */
    public static List<ReportingQuarter> recentQuarters(ReportingQuarter anchor, int count) {
        Objects.requireNonNull(anchor, "Il trimestre di partenza è obbligatorio");
        if (count < 1) {
            throw new IllegalArgumentException("Il numero di trimestri deve essere positivo.");
        }
        List<ReportingQuarter> result = new ArrayList<>(count);
        ReportingQuarter cursor = anchor;
        for (int i = 0; i < count; i++) {
            result.add(cursor);
            if (i + 1 < count && cursor.reportYear == MIN_YEAR && cursor.quarterNumber == 1) {
                break;
            }
            if (i + 1 < count) {
                cursor = cursor.previous();
            }
        }
        return List.copyOf(result);
    }

    /**
     * Indica se questo trimestre è già concluso rispetto al trimestre corrente (ipotesi ADR-011).
     *
     * @param currentQuarter trimestre corrente di riferimento
     * @return {@code true} se questo trimestre è strettamente precedente al trimestre corrente
     */
    public boolean isClosedAt(ReportingQuarter currentQuarter) {
        Objects.requireNonNull(currentQuarter, "Il trimestre corrente è obbligatorio");
        return this.compareTo(currentQuarter) < 0;
    }

    /**
     * Indica se questo trimestre è futuro rispetto al trimestre corrente.
     *
     * @param currentQuarter trimestre corrente di riferimento
     * @return {@code true} se questo trimestre è strettamente successivo al trimestre corrente
     */
    public boolean isFutureAt(ReportingQuarter currentQuarter) {
        Objects.requireNonNull(currentQuarter, "Il trimestre corrente è obbligatorio");
        return this.compareTo(currentQuarter) > 0;
    }

    /**
     * Restituisce l'ultimo giorno di calendario del trimestre.
     *
     * @return data di chiusura del trimestre
     */
    public LocalDate endDate() {
        return switch (quarterNumber) {
            case 1 -> LocalDate.of(reportYear, Month.MARCH, 31);
            case 2 -> LocalDate.of(reportYear, Month.JUNE, 30);
            case 3 -> LocalDate.of(reportYear, Month.SEPTEMBER, 30);
            case 4 -> LocalDate.of(reportYear, Month.DECEMBER, 31);
            default -> throw new IllegalStateException("Trimestre non valido: " + quarterNumber);
        };
    }

    /**
     * Restituisce l'istante di inizio del trimestre, cioè la mezzanotte di {@code Europe/Rome} del primo giorno.
     *
     * @return inizio del trimestre
     */
    public Instant startInstant() {
        return startOf(reportYear, quarterNumber);
    }

    /**
     * Restituisce l'istante di fine del trimestre, cioè l'inizio del trimestre successivo (mezzanotte {@code Europe/Rome}).
     * Non passa dal costruttore, quindi vale anche per {@link #MAX_YEAR}.
     *
     * @return fine (esclusiva) del trimestre
     */
    public Instant endInstant() {
        return quarterNumber == 4 ? startOf(reportYear + 1, 1) : startOf(reportYear, quarterNumber + 1);
    }

    private static Instant startOf(int year, int quarter) {
        return LocalDate.of(year, (quarter - 1) * 3 + 1, 1).atStartOfDay(ROME_ZONE).toInstant();
    }

    /**
     * Restituisce la scadenza indicativa di consegna per il trimestre (es. 7 giorni dopo la chiusura, ADR-011).
     *
     * @param graceDays giorni di tolleranza dopo la fine del trimestre (non negativo)
     * @return data limite indicativa
     */
    public LocalDate submissionDeadline(int graceDays) {
        if (graceDays < 0) {
            throw new IllegalArgumentException("I giorni di tolleranza non possono essere negativi.");
        }
        return endDate().plusDays(graceDays);
    }

    /**
     * Restituisce il trimestre precedente.
     *
     * @return trimestre immediatamente precedente
     */
    public ReportingQuarter previous() {
        if (quarterNumber == 1) {
            return new ReportingQuarter(reportYear - 1, 4);
        }
        return new ReportingQuarter(reportYear, quarterNumber - 1);
    }

    /**
     * Codice canonico nel formato {@code YYYY-Q#}.
     *
     * @return codice del trimestre
     */
    public String code() {
        return String.format(Locale.ROOT, "%04d-Q%d", reportYear, quarterNumber);
    }

    /**
     * Etichetta leggibile in italiano (es. {@code 4° trimestre 2026}).
     *
     * @return etichetta leggibile
     */
    public String label() {
        return quarterNumber + "° trimestre " + reportYear;
    }

    @Override
    public int compareTo(ReportingQuarter other) {
        int yearCmp = Integer.compare(this.reportYear, other.reportYear);
        return yearCmp != 0 ? yearCmp : Integer.compare(this.quarterNumber, other.quarterNumber);
    }

    @Override
    public String toString() {
        return code();
    }
}
