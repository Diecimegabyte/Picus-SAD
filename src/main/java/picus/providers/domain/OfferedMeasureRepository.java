package picus.providers.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Accesso alla persistenza delle misure erogate dalle OPT (US-05).
 *
 * <p>L'implementazione JPA si trova nel livello {@code infrastructure}.
 */
public interface OfferedMeasureRepository {

    /**
     * Salva o aggiorna una misura erogata.
     *
     * @param offeredMeasure l'entità da salvare
     * @return l'entità salvata
     */
    OfferedMeasure save(OfferedMeasure offeredMeasure);

    /**
     * Cerca una misura erogata per identificativo primario.
     *
     * @param id identificativo
     * @return l'entità se presente
     */
    Optional<OfferedMeasure> findById(UUID id);

    /**
     * Cerca una misura erogata per organizzazione e misura.
     *
     * @param organizationId identificativo dell'OPT
     * @param measureId identificativo della misura a catalogo
     * @return l'entità se presente
     */
    Optional<OfferedMeasure> findByOrganizationIdAndMeasureId(UUID organizationId, UUID measureId);

    /**
     * Elenca tutte le misure erogate da una specifica OPT.
     *
     * @param organizationId identificativo dell'OPT
     * @return lista di misure erogate
     */
    List<OfferedMeasure> findByOrganizationId(UUID organizationId);

    /** Lettura globale riservata ai casi d'uso Banco, dopo il controllo del ruolo. */
    List<OfferedMeasure> findAllForBanco();

    /**
     * Elenca tutte le erogazioni registrate per una specifica misura a catalogo.
     *
     * @param measureId identificativo della misura a catalogo
     * @return lista di misure erogate tra tutte le OPT
     */
    List<OfferedMeasure> findByMeasureId(UUID measureId);

    /**
     * Cancella una misura erogata.
     *
     * @param offeredMeasure entità da rimuovere
     */
    void delete(OfferedMeasure offeredMeasure);

    /**
     * Cancella la misura erogata per una data organizzazione e misura.
     *
     * @param organizationId identificativo dell'OPT
     * @param measureId identificativo della misura
     */
    void deleteByOrganizationIdAndMeasureId(UUID organizationId, UUID measureId);

    /**
     * Restituisce il conteggio totale di misure erogate dichiarate.
     *
     * @return numero di dichiarazioni
     */
    long count();
}
