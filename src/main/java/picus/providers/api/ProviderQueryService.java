package picus.providers.api;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Contratto del modulo {@code providers}: consultazione degli erogatori e delle misure che erogano.
 *
 * <p>Implementato dal livello {@code application} di {@code providers}. Nell'MVP lo usa il modulo
 * {@code requests} (Proposta) per mostrare al Banco l'elenco degli erogatori tra cui scegliere a
 * mano. I dati sono precaricati e in sola lettura.
 */
public interface ProviderQueryService {

    /**
     * Elenca gli erogatori che offrono una misura.
     *
     * @param measureId identificativo della misura
     * @return gli erogatori che offrono la misura, in lista vuota se nessuno la offre o la misura non esiste.
     *         Non restituisce mai {@code null}
     */
    List<ProviderView> findProvidersOffering(UUID measureId);

    /**
     * Elenca gli erogatori per misura ordinandoli rispetto al comune dell'OPT richiedente.
     *
     * @param measureId identificativo della misura
     * @param requestingOrganizationId identificativo dell'OPT richiedente
     * @return candidati ordinati: stesso comune, comuni confinanti, altri comuni
     */
    List<ProviderView> findProvidersOffering(UUID measureId, UUID requestingOrganizationId);

    /**
     * Cerca un erogatore per identificativo.
     *
     * @param providerId identificativo dell'erogatore
     * @return l'erogatore, oppure {@link Optional#empty()} se non esiste. Non restituisce mai {@code null}
     */
    Optional<ProviderView> findById(UUID providerId);

    /**
     * Elenca gli erogatori collegati all'account che risponde alle proposte: l'OPT erogatrice per la sua
     * organizzazione, l'Operatore pagato dal Banco per il suo utente. Passare {@code null} per il dato che non serve.
     *
     * @param userId utente che risponde, oppure {@code null}
     * @param organizationId OPT che risponde, oppure {@code null}
     * @return identificativi degli erogatori collegati, lista vuota se nessuno. Non restituisce mai {@code null}
     */
    List<UUID> findProviderIdsAnsweredBy(UUID userId, UUID organizationId);

    /**
     * Elenca tutte le misure erogate da una determinata organizzazione (OPT) con la relativa capacità (US-05).
     *
     * @param organizationId identificativo dell'organizzazione
     * @return lista di misure erogate, oppure lista vuota se l'organizzazione non ne eroga alcuna. Non restituisce mai {@code null}
     */
    List<OfferedMeasureView> findOfferedMeasuresByOrganization(UUID organizationId);

    /**
     * Fasce settimanali dichiarate per una misura, per OPT (US-31): una sola lettura per tutti i candidati.
     *
     * @param measureId identificativo della misura
     * @return fasce per identificativo dell'OPT, mappa vuota se nessuna OPT dichiara la misura. Non restituisce mai {@code null}
     */
    Map<UUID, List<WeeklySlotView>> findDeclaredSlotsByOrganization(UUID measureId);
}
