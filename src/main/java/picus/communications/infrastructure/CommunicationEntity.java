package picus.communications.infrastructure;

import jakarta.persistence.*;
import lombok.Getter;
import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.ContentFormat;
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

    /** Formato del testo (ADR-012). Le righe salvate prima del testo formattato restano PLAIN. */
    @Enumerated(EnumType.STRING)
    @Column(name = "content_format", nullable = false, length = 10)
    private ContentFormat contentFormat = ContentFormat.PLAIN;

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

    /** Account operatore risolti all'invio, per i gruppi di operatori (US-24 AC 3). */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "communication_target_operators",
            joinColumns = @JoinColumn(name = "communication_id")
    )
    @Column(name = "operator_account_id")
    private Set<UUID> targetOperatorIds = new HashSet<>();

    /** A chi è stata mandata, come la legge il Banco (es. «Gruppo «Parrocchie»», ADR-010 §1). */
    @Column(name = "audience_label", length = 200)
    private String audienceLabel;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 50)
    private CommunicationCategory category = CommunicationCategory.INSTITUTIONAL;

    @Column(name = "author_account_id", nullable = false)
    private UUID authorAccountId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "submission_fingerprint", length = 64)
    private String submissionFingerprint;

    protected CommunicationEntity() {}

    CommunicationEntity(
            UUID id,
            String title,
            String content,
            ContentFormat contentFormat,
            RecipientGroupType recipientGroup,
            Set<UUID> targetOrganizationIds,
            Set<UUID> targetOperatorIds,
            String audienceLabel,
            CommunicationCategory category,
            UUID authorAccountId,
            Instant createdAt,
            String submissionFingerprint
    ) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.contentFormat = contentFormat != null ? contentFormat : ContentFormat.PLAIN;
        this.recipientGroup = recipientGroup;
        this.targetOrganizationIds = targetOrganizationIds != null ? new HashSet<>(targetOrganizationIds) : new HashSet<>();
        this.targetOperatorIds = targetOperatorIds != null ? new HashSet<>(targetOperatorIds) : new HashSet<>();
        this.audienceLabel = audienceLabel;
        this.category = category != null ? category : CommunicationCategory.INSTITUTIONAL;
        this.authorAccountId = authorAccountId;
        this.createdAt = createdAt;
        this.submissionFingerprint = submissionFingerprint;
    }
}
