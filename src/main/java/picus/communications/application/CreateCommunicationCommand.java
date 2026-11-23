package picus.communications.application;

import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.RecipientGroupType;

import java.util.Set;
import java.util.UUID;

public record CreateCommunicationCommand(
        String title,
        String content,
        RecipientGroupType recipientGroup,
        UUID selectedGroupId,
        Set<UUID> excludedIds,
        CommunicationCategory category,
        UUID authorAccountId
) {}