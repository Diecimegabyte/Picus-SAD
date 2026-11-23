package picus.communications.domain;

import java.time.Instant;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public class Communication {

    private final UUID id;
    private final String title;
    private final String content;
    private final RecipientGroupType recipientGroup;
    private final Set<UUID> targetOrganizationIds;
    private final CommunicationCategory category;
    private final UUID authorAccountId;
    private final Instant createdAt;

    public Communication(
            UUID id,
            String title,
            String content,
            RecipientGroupType recipientGroup,
            Set<UUID> targetOrganizationIds,
            CommunicationCategory category,
            UUID authorAccountId,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id non può essere null");
        this.title = Objects.requireNonNull(title, "title non può essere null").trim();
        this.content = Objects.requireNonNull(content, "content non può essere null").trim();
        this.recipientGroup = Objects.requireNonNull(recipientGroup, "recipientGroup non può essere null");
        this.targetOrganizationIds = targetOrganizationIds != null ? Set.copyOf(targetOrganizationIds) : Collections.emptySet();
        this.category = category != null ? category : CommunicationCategory.INSTITUTIONAL;
        this.authorAccountId = Objects.requireNonNull(authorAccountId, "authorAccountId non può essere null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt non può essere null");
    }

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public RecipientGroupType getRecipientGroup() {
        return recipientGroup;
    }

    public Set<UUID> getTargetOrganizationIds() {
        return targetOrganizationIds;
    }

    public CommunicationCategory getCategory() {
        return category;
    }

    public UUID getAuthorAccountId() {
        return authorAccountId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isRecipient(UUID organizationId) {
        if (recipientGroup == RecipientGroupType.ALL_OPTS) {
            return true;
        }
        if (recipientGroup == RecipientGroupType.SPECIFIC_OPTS) {
            return organizationId != null && targetOrganizationIds.contains(organizationId);
        }
        return false;
    }
}