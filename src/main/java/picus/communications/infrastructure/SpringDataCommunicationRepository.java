package picus.communications.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import picus.communications.domain.RecipientGroupType;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

interface SpringDataCommunicationRepository extends JpaRepository<CommunicationEntity, UUID> {
    List<CommunicationEntity> findByRecipientGroupInOrderByCreatedAtDesc(Set<RecipientGroupType> recipientGroups);

    List<CommunicationEntity> findByIdInOrderByCreatedAtDesc(Collection<UUID> ids);
}
