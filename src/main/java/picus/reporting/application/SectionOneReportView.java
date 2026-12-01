package picus.reporting.application;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Vista di Sezione 1 per l'Operatore OPT sul trimestre selezionato (US-21).
 *
 * @param organizationName nome dell'OPT autenticata
 * @param quarterCode codice del trimestre (es. {@code 2026-Q4})
 * @param quarterLabel etichetta leggibile del trimestre
 * @param submissionDeadline scadenza indicativa di invio
 * @param status stato corrente ({@code Mancante}, {@code Bozza}, {@code Scaduta}, {@code Inviata})
 * @param updatedAt ultimo salvataggio, o {@code null} se mancante
 * @param submittedAt data invio definitivo, o {@code null} se non ancora inviata
 * @param submittedLate {@code true} se inviata oltre la scadenza indicativa
 * @param rows righe misura × categorie
 * @param history storico dei trimestri salvati dall'OPT
 * @param quarterClosed {@code true} se il trimestre è già chiuso e quindi inviabile definitivamente
 * @param futureQuarter {@code true} se il trimestre è futuro rispetto al trimestre corrente
 */
public record SectionOneReportView(
        String organizationName,
        String quarterCode,
        String quarterLabel,
        LocalDate submissionDeadline,
        SectionOneDisplayStatus status,
        Instant updatedAt,
        Instant submittedAt,
        boolean submittedLate,
        List<SectionOneMeasureRowView> rows,
        List<SectionOneHistoryItemView> history,
        boolean quarterClosed,
        boolean futureQuarter) {

    /**
     * Indica se i dati del trimestre possono ancora essere modificati dall'OPT (bozza).
     *
     * @return {@code true} se il trimestre non è futuro e non è ancora stato inviato
     */
    public boolean editable() {
        return status != SectionOneDisplayStatus.SUBMITTED && !futureQuarter;
    }

    /**
     * Indica se la dichiarazione può essere inviata definitivamente al Banco (solo a trimestre chiuso).
     *
     * @return {@code true} se modificabile e riferita a un trimestre già chiuso
     */
    public boolean submittable() {
        return editable() && quarterClosed;
    }
}
