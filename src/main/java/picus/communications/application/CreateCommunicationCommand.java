package picus.communications.application;

import picus.communications.domain.RecipientGroupType;
import java.util.UUID;

public record CreateCommunicationCommand(
        String title,
        String content,
        RecipientGroupType recipientGroup,
        UUID authorAccountId
) {}