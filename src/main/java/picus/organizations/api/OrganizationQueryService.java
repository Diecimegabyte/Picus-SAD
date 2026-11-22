package picus.organizations.api;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Contratto del modulo {@code organizations}: consultazione dell'anagrafica del Banco e delle OPT.
 *
 * <p>Implementato dal livello {@code application} di {@code organizations}. Nell'MVP lo usa il
 * modulo {@code requests} (Proposta) per verificare l'OPT richiedente. Nell'MVP i dati sono di
 * sola lettura e precaricati.
 */
public interface OrganizationQueryService {

    /**
     * Cerca un'organizzazione per identificativo.
     *
     * @param organizationId identificativo dell'organizzazione
     * @return l'organizzazione, oppure {@link Optional#empty()} se non esiste. Non restituisce mai {@code null}
     */
    Optional<OrganizationView> findById(UUID organizationId);

    /**
     * Verifica se un'organizzazione esiste nell'anagrafica.
     *
     * <p>Verifica solo l'esistenza: lo stato di attività (la "attiva" della module view) non fa
     * ancora parte del contratto e va validato con il gruppo.
     *
     * @param organizationId identificativo dell'organizzazione
     * @return {@code true} se l'organizzazione esiste, {@code false} altrimenti
     */
    boolean exists(UUID organizationId);

    /**
     * Restituisce tutte le organizzazioni di tipo OPT registrate nel sistema.
     *
     * @return elenco delle OPT, lista vuota se nessuna presente
     */
    List<OrganizationView> findAllOpts();
}
