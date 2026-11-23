package picus.communications.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class Communication {

    private final UUID id;
    private final String title;
    private final String content;
    private final RecipientGroupType recipientGroup;
    private final UUID authorAccountId;
    private final Instant createdAt;

    public Communication(
            UUID id,
            String title,
            String content,
            RecipientGroupType recipientGroup,
            UUID authorAccountId,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id non può essere null");
        this.title = Objects.requireNonNull(title, "title non può essere null").trim();
        this.content = Objects.requireNonNull(content, "content non può essere null").trim();
        this.recipientGroup = Objects.requireNonNull(recipientGroup, "recipientGroup non può essere null");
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

    public UUID getAuthorAccountId() {
        return authorAccountId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}