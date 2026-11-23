package picus.communications.application;

import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.RecipientGroupType;

import java.util.Set;
import java.util.UUID;

public record CreateCommunicationCommand(
        String title,
        String content,
        RecipientGroupType recipientGroup,
        Set<UUID> targetOrganizationIds,
        CommunicationCategory category,
        UUID authorAccountId
) {}