package picus.reporting.application;

import java.util.List;
import java.util.Map;
import picus.reporting.api.SectionOneAggregateView;

/**
 * Consolidamento trimestrale per il Banco (US-17, ADR-011): schede operatori inviate, Sezione 1 inviata
 * per OPT e statistiche delle richieste per OPT. Non contiene dati degli assistiti (QS-03).
 *
 * @param quarterCode codice del trimestre (es. {@code 2026-Q4})
 * @param quarterLabel etichetta leggibile del trimestre
 * @param operators schede operatori inviate, ordinate per cognome e nome
 * @param operatorTotals totali sulle sole schede inviate
 * @param opts righe per OPT, ordinate per nome
 * @param optAssistedByCategoryTotals somma per {@code SectionOneCategory.name()} su tutte le righe OPT, in ordine di enum
 * @param optAssistedTotal somma degli assistiti per misura (Donne + Uomini) di tutte le righe OPT
 * @param totalRequestsCreated richieste create nel trimestre da tutte le OPT
 * @param totalRequestsAccepted richieste accettate nel trimestre da tutte le OPT
 * @param sectionOne aggregato trimestrale di Sezione 1 delle sole consegne inviate
 */
public record QuarterlySummaryView(
        String quarterCode,
        String quarterLabel,
        List<OperatorSummaryRowView> operators,
        OperatorSummaryTotalsView operatorTotals,
        List<OptSummaryRowView> opts,
        Map<String, Long> optAssistedByCategoryTotals,
        long optAssistedTotal,
        long totalRequestsCreated,
        long totalRequestsAccepted,
        SectionOneAggregateView sectionOne) {
}
