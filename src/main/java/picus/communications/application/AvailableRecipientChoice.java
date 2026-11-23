package picus.communications.application;

import java.util.UUID;

/**
 * Destinatario selezionabile nei form di creazione/modifica a mano (US-24).
 */
public record AvailableRecipientChoice(
        UUID id,
        String displayName,
        String categoryOrDetail) {
}
