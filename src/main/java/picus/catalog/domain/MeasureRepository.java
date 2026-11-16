package picus.catalog.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Accesso al catalogo delle misure. L'implementazione JPA si trova nel livello {@code infrastructure}.
 */
public interface MeasureRepository {

    /**
     * Elenca tutte le misure attualmente attive.
     *
     * @return lista delle misure attive
     */
    List<Measure> findAllActive();

    /**
     * Elenca tutte le misure, attive e disattivate, ordinate per nome (gestione del Banco).
     *
     * @return lista di tutte le misure
     */
    List<Measure> findAllByOrderByNameAsc();

    /**
     * Cerca una misura per identificativo.
     *
     * @param id identificativo della misura
     * @return la misura se presente, {@link Optional#empty()} altrimenti
     */
    Optional<Measure> findById(UUID id);

    /**
     * Verifica l'esistenza di una misura con il nome specificato, senza distinguere maiuscole e minuscole.
     *
     * @param name nome della misura
     * @return {@code true} se esiste già una misura con questo nome
     */
    boolean existsByNameIgnoreCase(String name);

    /**
     * Restituisce il numero totale di misure nel catalogo.
     *
     * @return conteggio totale delle misure
     */
    long count();

    /**
     * Salva o aggiorna una misura.
     *
     * @param measure la misura da salvare
     * @return la misura salvata
     */
    Measure save(Measure measure);
}
