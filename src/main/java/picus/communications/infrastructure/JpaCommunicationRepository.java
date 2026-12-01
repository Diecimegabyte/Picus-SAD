package picus.communications.infrastructure;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import picus.communications.domain.Communication;
import picus.communications.domain.CommunicationRepository;
import picus.communications.domain.RecipientGroupType;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class JpaCommunicationRepository implements CommunicationRepository {

    private final SpringDataCommunicationRepository springData;
    private final EntityManager entityManager;

    @Override
    public void save(Communication communication) {
        CommunicationEntity entity = new CommunicationEntity(
                communication.getId(),
                communication.getTitle(),
                communication.getContent(),
                communication.getContentFormat(),
                communication.getRecipientGroup(),
                communication.getTargetOrganizationIds(),
                communication.getTargetOperatorIds(),
                communication.getAudienceLabel(),
                communication.getCategory(),
                communication.getAuthorAccountId(),
                communication.getCreatedAt(),
                communication.getSubmissionFingerprint()
        );
        // persist e non save: con l'id già assegnato save farebbe merge e due invii concorrenti con lo stesso id
        // si sovrascriverebbero; persist invece fallisce sulla chiave primaria.
        entityManager.persist(entity);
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
    public List<Communication> findAllByIds(Collection<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return springData.findByIdInOrderByCreatedAtDesc(ids)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    private Communication toDomain(CommunicationEntity entity) {
        return new Communication(
                entity.getId(),
                entity.getTitle(),
                entity.getContent(),
                entity.getContentFormat(),
                entity.getRecipientGroup(),
                entity.getTargetOrganizationIds(),
                entity.getTargetOperatorIds(),
                entity.getAudienceLabel(),
                entity.getCategory(),
                entity.getAuthorAccountId(),
                entity.getCreatedAt(),
                entity.getSubmissionFingerprint()
        );
    }
}