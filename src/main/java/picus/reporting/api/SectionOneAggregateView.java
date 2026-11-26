package picus.reporting.api;

import java.util.List;

/**
 * Riepilogo aggregato trimestrale dei dati di Sezione 1 inviati dalle OPT (US-21, US-17, ADR-011).
 * Le categorie sono sovrapponibili: la vista non espone un totale di persone distinte né dati degli assistiti (QS-03).
 *
 * @param quarterCode codice del trimestre (es. {@code 2026-Q4})
 * @param quarterLabel etichetta leggibile del trimestre
 * @param submittedOptCount numero di OPT che hanno inviato i dati nel trimestre
 * @param measures riepilogo per misura e categoria
 */
public record SectionOneAggregateView(
        String quarterCode,
        String quarterLabel,
        int submittedOptCount,
        List<SectionOneMeasureAggregateView> measures) {
}
