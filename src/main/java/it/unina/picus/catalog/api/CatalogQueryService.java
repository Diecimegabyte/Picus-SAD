package it.unina.picus.catalog.api;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Contratto del modulo {@code catalog}: consultazione del catalogo delle misure di sostegno.
 *
 * <p>Implementato dal livello {@code application} di {@code catalog}. Nell'MVP lo usa il modulo
 * {@code requests} (Proposta) per presentare le misure e verificare quella scelta. Il catalogo è
 * precaricato e in sola lettura.
 */
public interface CatalogQueryService {

    /**
     * Elenca le misure attive del catalogo, cioè le 11 misure più «Altro» (Fonte: requisiti).
     *
     * @return le misure attive, in lista vuota se il catalogo non ha misure. Non restituisce mai {@code null}
     */
    List<MeasureView> activeMeasures();

    /**
     * Cerca una misura per identificativo.
     *
     * @param measureId identificativo della misura
     * @return la misura, oppure {@link Optional#empty()} se non esiste. Non restituisce mai {@code null}
     */
    Optional<MeasureView> findById(UUID measureId);
}
