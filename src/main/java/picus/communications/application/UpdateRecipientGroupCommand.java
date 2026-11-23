package picus.communications.application;

import java.util.Set;
import java.util.UUID;
import picus.communications.api.GroupCompositionType;
import picus.communications.api.RecipientGroupType;

/**
 * Comando per l'aggiornamento di un gruppo di destinatari (US-24).
 */
public record UpdateRecipientGroupCommand(
        String name,
        String description,
        RecipientGroupType targetType,
        GroupCompositionType compositionType,
        String filterTypology,
        Set<UUID> memberIds) {
}
