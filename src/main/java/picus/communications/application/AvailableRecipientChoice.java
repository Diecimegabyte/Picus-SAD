package picus.communications.application;

import java.util.UUID;

/**
 * Destinatario selezionabile nei form di creazione/modifica a mano (US-24).
 *
 * @param id identificativo dell'OPT o dell'account operatore
 * @param displayName nome mostrato
 * @param typology tipologia (dell'OPT o dell'operatore), {@code null} se non indicata
 * @param municipality comune dell'OPT, {@code null} per gli operatori
 */
public record AvailableRecipientChoice(
        UUID id,
        String displayName,
        String typology,
        String municipality) {
}
