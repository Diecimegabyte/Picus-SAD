package picus.reporting.application;

import java.time.Instant;
import java.util.List;

/**
 * Vista di Sezione 1 per l'Operatore OPT sul trimestre selezionato (US-21).
 *
 * @param organizationName nome dell'OPT autenticata
 * @param quarterCode codice del trimestre (es. {@code 2026-Q4})
 * @param quarterLabel etichetta leggibile del trimestre
 * @param status stato corrente ({@code Mancante}, {@code Bozza}, {@code Inviata})
 * @param updatedAt ultimo salvataggio, o {@code null} se mancante
 * @param submittedAt data invio definitivo, o {@code null} se non ancora inviata
 * @param rows righe misura × categorie
 * @param history storico dei trimestri salvati dall'OPT
 */
public record SectionOneReportView(
        String organizationName,
        String quarterCode,
        String quarterLabel,
        SectionOneDisplayStatus status,
        Instant updatedAt,
        Instant submittedAt,
        List<SectionOneMeasureRowView> rows,
        List<SectionOneHistoryItemView> history) {

    /**
     * Indica se i dati del trimestre possono ancora essere modificati dall'OPT.
     *
     * @return {@code true} finché la dichiarazione non è stata inviata
     */
    public boolean editable() {
        return status != SectionOneDisplayStatus.SUBMITTED;
    }
}
