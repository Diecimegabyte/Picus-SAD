package picus.communications.application;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.api.RecipientGroupQueryService;
import picus.communications.api.RecipientGroupSummaryView;
import picus.communications.api.RecipientGroupType;
import picus.communications.api.ResolvedRecipientView;

/**
 * Implementazione del contratto API pubblico di consultazione gruppi e risoluzione destinatari (US-24, ADR-007).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class RecipientGroupQueryServiceImpl implements RecipientGroupQueryService {

    private final RecipientGroupService recipientGroupService;

    @Override
    public List<RecipientGroupSummaryView> findAllGroups() {
        return recipientGroupService.listAllGroups();
    }

    @Override
    public Optional<RecipientGroupSummaryView> findGroupById(UUID groupId) {
        return recipientGroupService.findGroupSummaryById(groupId);
    }

    @Override
    public List<RecipientGroupSummaryView> findGroupsByTargetType(RecipientGroupType targetType) {
        return recipientGroupService.listGroupsByTargetType(targetType);
    }

    @Override
    public List<ResolvedRecipientView> resolveRecipients(UUID groupId, Set<UUID> excludedIds) {
        return recipientGroupService.resolveRecipients(groupId, excludedIds);
    }
}
