package picus.communications.infrastructure;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import picus.communications.domain.Communication;
import picus.communications.domain.CommunicationRepository;
import picus.communications.domain.RecipientGroupType;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class JpaCommunicationRepository implements CommunicationRepository {

    private final SpringDataCommunicationRepository springData;

    @Override
    public void save(Communication communication) {
        CommunicationEntity entity = new CommunicationEntity(
                communication.getId(),
                communication.getTitle(),
                communication.getContent(),
                communication.getRecipientGroup(),
                communication.getTargetOrganizationIds(),
                communication.getTargetOperatorIds(),
                communication.getAudienceLabel(),
                communication.getCategory(),
                communication.getAuthorAccountId(),
                communication.getCreatedAt()
        );
        springData.save(entity);
    }

    @Override
    public Optional<Communication> findById(UUID id) {
        return springData.findById(id).map(this::toDomain);
    }

    @Override
    public List<Communication> findByRecipientGroupIn(Set<RecipientGroupType> recipientGroups) {
        if (recipientGroups == null || recipientGroups.isEmpty()) {
            return List.of();
        }
        return springData.findByRecipientGroupInOrderByCreatedAtDesc(recipientGroups)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<Communication> findForOrganization(UUID organizationId) {
        if (organizationId == null) {
            return List.of();
        }
        return springData.findForOrganizationOrderByCreatedAtDesc(organizationId)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<Communication> findForOperator(UUID operatorAccountId) {
        if (operatorAccountId == null) {
            return List.of();
        }
        return springData.findForOperatorOrderByCreatedAtDesc(operatorAccountId)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    private Communication toDomain(CommunicationEntity entity) {
        return new Communication(
                entity.getId(),
                entity.getTitle(),
                entity.getContent(),
                entity.getRecipientGroup(),
                entity.getTargetOrganizationIds(),
                entity.getTargetOperatorIds(),
                entity.getAudienceLabel(),
                entity.getCategory(),
                entity.getAuthorAccountId(),
                entity.getCreatedAt()
        );
    }
}