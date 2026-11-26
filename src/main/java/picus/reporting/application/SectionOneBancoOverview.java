package picus.reporting.application;

import java.util.List;
import java.util.Map;
import picus.reporting.domain.SectionOneCategory;

/**
 * Vista aggregata trimestrale di Sezione 1 consultabile dal Banco (US-21, ADR-011).
 * Gli aggregati includono esclusivamente le consegne in stato {@code Inviata}.
 *
 * @param quarterCode codice del trimestre
 * @param quarterLabel etichetta leggibile del trimestre
 * @param totalOptCount numero totale di OPT in anagrafica
 * @param submittedCount numero di OPT che hanno inviato i dati
 * @param draftCount numero di OPT con bozza salvata ma non ancora inviata
 * @param missingCount numero di OPT senza bozza né invio
 * @param aggregatedRows totali per misura e categoria sulle sole consegne inviate
 * @param totalsByCategory totali complessivi per singola categoria (categorie sovrapponibili)
 * @param optStatuses elenco dello stato di consegna per ciascuna OPT
 */
public record SectionOneBancoOverview(
        String quarterCode,
        String quarterLabel,
        int totalOptCount,
        int submittedCount,
        int draftCount,
        int missingCount,
        List<SectionOneMeasureRowView> aggregatedRows,
        Map<SectionOneCategory, Long> totalsByCategory,
        List<SectionOneOptStatusView> optStatuses) {
}
