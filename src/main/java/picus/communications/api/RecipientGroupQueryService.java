package picus.communications.api;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Contratto del modulo {@code communications}: consultazione dei gruppi e risoluzione dei destinatari.
 *
 * <p>Predisposto per il consumo da parte di US-12 (invio comunicazioni), garantendo la risoluzione
 * dello snapshot immutabile dei destinatari al momento dell'invio con supporto alle esclusioni puntuali (AC 3, ADR-007).
 */
public interface RecipientGroupQueryService {

    /**
     * Elenca tutti i gruppi di destinatari definiti dal Banco.
     *
     * @return elenco sintetico dei gruppi, lista vuota se nessuno definito
     */
    List<RecipientGroupSummaryView> findAllGroups();

    /**
     * Cerca un gruppo di destinatari per identificativo.
     *
     * @param groupId identificativo del gruppo
     * @return vista sintetica del gruppo o {@link Optional#empty()} se non trovato
     */
    Optional<RecipientGroupSummaryView> findGroupById(UUID groupId);

    /**
     * Elenca i gruppi filtrati per tipologia di destinatari (OPT o OPERATORE).
     *
     * @param targetType tipologia destinatari cercata
     * @return elenco dei gruppi della tipologia indicata
     */
    List<RecipientGroupSummaryView> findGroupsByTargetType(RecipientGroupType targetType);

    /**
     * Risolve i destinatari effettivi appartenenti al gruppo, applicando le eventuali esclusioni puntuali (US-24 AC 3).
     *
     * @param groupId identificativo del gruppo da risolvere
     * @param excludedIds insieme di identificativi di destinatari da escludere dalla lista finale (opzionale, può essere vuoto o null)
     * @return lista dei destinatari risolti non esclusi
     */
    List<ResolvedRecipientView> resolveRecipients(UUID groupId, Set<UUID> excludedIds);
}
