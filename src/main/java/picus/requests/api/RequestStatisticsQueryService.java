package picus.requests.api;

import java.time.Instant;
import java.util.List;

/**
 * Contratto del modulo {@code requests}: conteggi delle richieste per organizzazione OPT nel periodo,
 * per il riepilogo trimestrale (US-17).
 *
 * <p>Implementato dal livello {@code application} di {@code requests}.
 */
public interface RequestStatisticsQueryService {

    /**
     * Conta, per ogni organizzazione OPT, le richieste create e quelle accettate nell'intervallo.
     *
     * <p>L'intervallo è semiaperto {@code [from, to)}: una richiesta creata o accettata esattamente in
     * {@code to} non rientra. Le organizzazioni senza richieste nell'intervallo non compaiono nel risultato.
     * Richiede ruolo {@code OPERATORE_BANCO}.
     *
     * @param from inizio dell'intervallo, incluso
     * @param to fine dell'intervallo, esclusa
     * @return un conteggio per organizzazione con almeno una richiesta creata o accettata nel periodo
     */
    List<OrganizationRequestCountView> countByOrganization(Instant from, Instant to);
}
