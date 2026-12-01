package picus.reporting.api;

/**
 * Contratto pubblico di {@code reporting} per il contatore del menu del Banco (#149, US-18): quanti operatori attivi
 * devono ancora inviare la scheda dell'ultimo trimestre chiuso. Solo un numero, nessun dato degli operatori.
 *
 * <p>Usato dallo shell per il badge «Schede operatori». Proposta registrata in {@code 09-api-dei-moduli.md} §6.
 */
public interface QuarterlySheetReminderQueryService {

    /**
     * Operatori attivi con la scheda dell'ultimo trimestre chiuso in bozza o mancante. Solo per il Banco.
     *
     * @return quanti sono da sollecitare, 0 se nessuno
     */
    long operatorsToRemind();
}
