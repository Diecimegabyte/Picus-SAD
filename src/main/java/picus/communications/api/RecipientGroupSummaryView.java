package picus.communications.api;

import java.util.UUID;

/**
 * Vista sintetica di un gruppo di destinatari (US-24).
 *
 * <p>Non contiene dati identificativi di assistiti né informazioni anagrafiche riservate (QS-03).
 *
 * @param id identificativo univoco del gruppo
 * @param name nome del gruppo
 * @param description descrizione delle finalità del gruppo
 * @param targetType tipologia destinatari (OPT o OPERATORE)
 * @param compositionType modalità di composizione (TIPOLOGIA o MANUALE)
 * @param filterTypology valore della tipologia/categoria usata come filtro, o {@code null} se a mano
 * @param memberCount numero di destinatari associati o risolti
 */
public record RecipientGroupSummaryView(
        UUID id,
        String name,
        String description,
        RecipientGroupType targetType,
        GroupCompositionType compositionType,
        String filterTypology,
        int memberCount) {
}
