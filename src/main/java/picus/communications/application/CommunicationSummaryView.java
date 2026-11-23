package picus.communications.application;

import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.RecipientGroupType;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Comunicazione come la mostrano le pagine del Banco e dei destinatari (US-12, US-13).
 */
public record CommunicationSummaryView(
        UUID id,
        String title,
        String content,
        RecipientGroupType recipientGroup,
        Set<UUID> targetOrganizationIds,
        String audienceLabel,
        CommunicationCategory category,
        Instant createdAt,
        List<AttachmentMetadata> attachments
) {
    public CommunicationSummaryView {
        attachments = attachments == null ? List.of() : List.copyOf(attachments);
    }

    public CommunicationSummaryView(
            UUID id,
            String title,
            String content,
            RecipientGroupType recipientGroup,
            Set<UUID> targetOrganizationIds,
            String audienceLabel,
            CommunicationCategory category,
            Instant createdAt
    ) {
        this(id, title, content, recipientGroup, targetOrganizationIds, audienceLabel, category, createdAt, List.of());
    }
}