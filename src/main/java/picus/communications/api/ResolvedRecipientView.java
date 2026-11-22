package picus.communications.api;

import java.util.UUID;

/**
 * Destinatario effettivo risolto all'interno di un gruppo (US-24 AC 3, ADR-007).
 *
 * <p>Predisposto per essere consumato dall'invio delle comunicazioni (US-12) per creare
 * lo snapshot immutabile dei destinatari al momento dell'invio.
 *
 * @param recipientId identificativo dell'organizzazione OPT o dell'account operatore
 * @param displayName nome visualizzato del destinatario (ragione sociale OPT o nome operatore)
 * @param recipientType tipologia destinatario (OPT o OPERATORE)
 * @param detail informazione accessoria (es. comune per l'OPT o tipologia per l'operatore)
 */
public record ResolvedRecipientView(
        UUID recipientId,
        String displayName,
        RecipientGroupType recipientType,
        String detail) {
}
