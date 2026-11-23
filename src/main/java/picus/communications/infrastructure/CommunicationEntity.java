package picus.communications.infrastructure;

import jakarta.persistence.*;
import lombok.Getter;
import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.RecipientGroupType;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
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

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "communication_target_organizations",
            joinColumns = @JoinColumn(name = "communication_id")
    )
    @Column(name = "organization_id")
    private Set<UUID> targetOrganizationIds = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 50)
    private CommunicationCategory category = CommunicationCategory.INSTITUTIONAL;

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
            Set<UUID> targetOrganizationIds,
            CommunicationCategory category,
            UUID authorAccountId,
            Instant createdAt
    ) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.recipientGroup = recipientGroup;
        this.targetOrganizationIds = targetOrganizationIds != null ? new HashSet<>(targetOrganizationIds) : new HashSet<>();
        this.category = category != null ? category : CommunicationCategory.INSTITUTIONAL;
        this.authorAccountId = authorAccountId;
        this.createdAt = createdAt;
    }
}