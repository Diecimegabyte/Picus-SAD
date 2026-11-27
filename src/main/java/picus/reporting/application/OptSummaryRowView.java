package picus.reporting.application;

import java.util.Map;

/**
 * Riga di un'OPT nel riepilogo trimestrale (US-17): Sezione 1 e statistiche delle richieste nel trimestre.
 *
 * @param optName nome dell'OPT, oppure {@code "OPT non trovata"} se non è in anagrafica
 * @param sectionOneSubmitted {@code true} se l'OPT ha inviato la Sezione 1 nel trimestre
 * @param assistedByCategory persone assistite per {@code SectionOneCategory.name()}, in ordine di enum (0 se assente)
 * @param assistedTotal somma di Donne e Uomini su tutte le misure della Sezione 1 inviata (ADR-011: le altre categorie si sovrappongono)
 * @param requestsCreated richieste create nel trimestre
 * @param requestsAccepted richieste accettate nel trimestre
 */
public record OptSummaryRowView(
        String optName,
        boolean sectionOneSubmitted,
        Map<String, Long> assistedByCategory,
        long assistedTotal,
        long requestsCreated,
        long requestsAccepted) {
}
