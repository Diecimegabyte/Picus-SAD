package picus.organizations.api;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Elenco dei comuni e delle province della Campania, con le adiacenze tra comuni.
 *
 * <p>I dati sono i confini ISTAT del 1/1/2026, licenza CC-BY 4.0, generati da
 * {@code tools/mappa/genera-mappa.mjs}.
 */
public interface MunicipalityDirectory {

    /**
     * Tutti i comuni, ordinati per nome secondo la collation italiana.
     *
     * @return i comuni, mai {@code null}
     */
    List<Municipality> all();

    /**
     * Cerca un comune per codice ISTAT.
     *
     * @param code codice ISTAT
     * @return il comune, oppure {@link Optional#empty()} se il codice è nullo, vuoto o sconosciuto
     */
    Optional<Municipality> find(String code);

    /**
     * Cerca un comune per nome, senza distinguere maiuscole e spazi ai bordi.
     *
     * @param name nome del comune
     * @return il comune, oppure {@link Optional#empty()} se il nome è nullo, vuoto o sconosciuto
     */
    Optional<Municipality> findByName(String name);

    /**
     * Tutte le province, ordinate per codice.
     *
     * @return le province, mai {@code null}
     */
    List<Province> provinces();

    /**
     * Comuni raggruppati per provincia, nell'ordine delle province.
     *
     * @return mappa provincia -> comuni ordinati per nome
     */
    Map<Province, List<Municipality>> byProvince();

    /**
     * Verifica se due comuni confinano.
     *
     * @param codeA codice ISTAT del primo comune
     * @param codeB codice ISTAT del secondo comune
     * @return {@code true} se sono adiacenti; {@code false} se un codice è nullo o se i codici coincidono
     */
    boolean areAdjacent(String codeA, String codeB);
}
