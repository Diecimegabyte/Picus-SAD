package picus.communications.infrastructure;

import jakarta.persistence.*;
import lombok.Getter;
import picus.communications.domain.RecipientGroupType;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "communications")
@Getter
class CommunicationEntity {

    @Id
    private UUID id;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "recipient_group", nullable = false, length = 50)
    private RecipientGroupType recipientGroup;

    @Column(name = "author_account_id", nullable = false)
    private UUID authorAccountId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected CommunicationEntity() {}

    CommunicationEntity(
            UUID id,
            String title,
            String content,
            RecipientGroupType recipientGroup,
            UUID authorAccountId,
            Instant createdAt
    ) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.recipientGroup = recipientGroup;
        this.authorAccountId = authorAccountId;
        this.createdAt = createdAt;
    }
}