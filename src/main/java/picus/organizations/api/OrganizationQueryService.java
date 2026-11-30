package picus.organizations.api;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Contratto del modulo {@code organizations}: consultazione dell'anagrafica del Banco e delle OPT.
 *
 * <p>Implementato dal livello {@code application} di {@code organizations}. Lo usano {@code identity}
 * (US-01 e US-19), {@code providers} (US-05) e {@code communications} (US-24, elenco delle OPT per i
 * gruppi di destinatari); {@code requests} non lo usa ({@code docs/architecture/09-api-dei-moduli.md} §3.2).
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
     * Verifica se esiste già una OPT con il codice fiscale indicato.
     *
     * @param taxCode codice fiscale da cercare
     * @return {@code true} se esiste una OPT con il codice fiscale, {@code false} altrimenti
     */
    boolean existsOptByTaxCode(String taxCode);

    /**
     * Restituisce tutte le OPT dell'anagrafica, senza ordine garantito (US-24).
     *
     * <p>Il Banco non compare. La tipologia di ciascuna OPT è in {@link OrganizationView#category()},
     * {@code null} se l'Amministratore Account non l'ha indicata.
     *
     * @return elenco delle OPT, lista vuota se nessuna presente
     */
    List<OrganizationView> findAllOpts();
}
