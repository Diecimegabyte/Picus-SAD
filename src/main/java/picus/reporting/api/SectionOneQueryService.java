package picus.reporting.api;

/**
 * Contratto pubblico del modulo {@code reporting} per la consultazione dei dati aggregati di Sezione 1
 * (US-21, predisposto per US-17, ADR-011).
 */
public interface SectionOneQueryService {

    /**
     * Restituisce i conteggi aggregati delle sole consegne inviate dalle OPT nel trimestre indicato.
     *
     * @param year anno solare (2020..2100)
     * @param quarter trimestre da 1 a 4
     * @return aggregato trimestrale per misura e categoria
     */
    SectionOneAggregateView aggregateForQuarter(int year, int quarter);
}
