package picus.communications.domain;

import java.time.Instant;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Comunicazione istituzionale inviata dal Banco (US-12).
 *
 * <p>Per i tipi «selezionati» conserva gli identificativi risolti all'invio: le OPT in
 * {@code targetOrganizationIds}, gli account operatore in {@code targetOperatorIds}. L'etichetta
 * {@code audienceLabel} dice al Banco a chi l'ha mandata, per esempio «Gruppo «Parrocchie»» (ADR-010 §1).
 */
public class Communication {

    private final UUID id;
    private final String title;
    private final String content;
    private final RecipientGroupType recipientGroup;
    private final Set<UUID> targetOrganizationIds;
    private final Set<UUID> targetOperatorIds;
    private final String audienceLabel;
    private final CommunicationCategory category;
    private final UUID authorAccountId;
    private final Instant createdAt;
    /** Impronta dei dati dell'invio: riconosce un reinvio identico con lo stesso id (null per le comunicazioni senza impronta). */
    private final String submissionFingerprint;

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
        this(id, title, content, recipientGroup, targetOrganizationIds, Set.of(), null, category, authorAccountId, createdAt);
    }

    public Communication(
            UUID id,
            String title,
            String content,
            RecipientGroupType recipientGroup,
            Set<UUID> targetOrganizationIds,
            Set<UUID> targetOperatorIds,
            String audienceLabel,
            CommunicationCategory category,
            UUID authorAccountId,
            Instant createdAt
    ) {
        this(id, title, content, recipientGroup, targetOrganizationIds, targetOperatorIds, audienceLabel, category,
                authorAccountId, createdAt, null);
    }

    public Communication(
            UUID id,
            String title,
            String content,
            RecipientGroupType recipientGroup,
            Set<UUID> targetOrganizationIds,
            Set<UUID> targetOperatorIds,
            String audienceLabel,
            CommunicationCategory category,
            UUID authorAccountId,
            Instant createdAt,
            String submissionFingerprint
    ) {
        this.id = Objects.requireNonNull(id, "id non può essere null");
        this.title = Objects.requireNonNull(title, "title non può essere null").trim();
        this.content = Objects.requireNonNull(content, "content non può essere null").trim();
        this.recipientGroup = Objects.requireNonNull(recipientGroup, "recipientGroup non può essere null");
        this.targetOrganizationIds = targetOrganizationIds != null ? Set.copyOf(targetOrganizationIds) : Collections.emptySet();
        this.targetOperatorIds = targetOperatorIds != null ? Set.copyOf(targetOperatorIds) : Collections.emptySet();
        this.audienceLabel = audienceLabel == null || audienceLabel.isBlank() ? recipientGroup.label() : audienceLabel.trim();
        this.category = category != null ? category : CommunicationCategory.INSTITUTIONAL;
        this.authorAccountId = Objects.requireNonNull(authorAccountId, "authorAccountId non può essere null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt non può essere null");
        this.submissionFingerprint = submissionFingerprint;
    }

    public String getSubmissionFingerprint() {
        return submissionFingerprint;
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

    public Set<UUID> getTargetOperatorIds() {
        return targetOperatorIds;
    }

    public String getAudienceLabel() {
        return audienceLabel;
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

    /**
     * Dice se un'OPT è tra i destinatari.
     *
     * @param organizationId identificativo dell'OPT
     * @return {@code true} se la comunicazione va a tutte le OPT o a quella OPT
     */
    public boolean isRecipient(UUID organizationId) {
        if (recipientGroup == RecipientGroupType.ALL_OPTS) {
            return true;
        }
        if (recipientGroup == RecipientGroupType.SPECIFIC_OPTS) {
            return organizationId != null && targetOrganizationIds.contains(organizationId);
        }
        return false;
    }

    /**
     * Dice se un operatore pagato dal Banco è tra i destinatari (gruppi di operatori, US-24).
     *
     * @param operatorAccountId identificativo dell'account operatore
     * @return {@code true} se la comunicazione va a tutti gli operatori o a quell'operatore
     */
    public boolean isOperatorRecipient(UUID operatorAccountId) {
        if (recipientGroup == RecipientGroupType.ALL_OPERATORS) {
            return true;
        }
        if (recipientGroup == RecipientGroupType.SPECIFIC_OPERATORS) {
            return operatorAccountId != null && targetOperatorIds.contains(operatorAccountId);
        }
        return false;
    }
}
