package picus.communications.application;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import picus.communications.api.GroupCompositionType;
import picus.communications.api.RecipientGroupType;
import picus.communications.api.ResolvedRecipientView;

/**
 * Vista di dettaglio di un gruppo di destinatari per la presentazione web (US-24).
 */
public record RecipientGroupDetailsView(
        UUID id,
        Long version,
        String name,
        String description,
        RecipientGroupType targetType,
        GroupCompositionType compositionType,
        String filterTypology,
        Set<UUID> memberIds,
        List<ResolvedRecipientView> resolvedRecipients,
        Instant createdAt,
        String createdBy,
        Instant updatedAt,
        String updatedBy) {
}
