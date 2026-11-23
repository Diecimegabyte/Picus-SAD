package picus.communications.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import picus.communications.domain.RecipientGroupType;

import java.util.List;
import java.util.Set;
import java.util.UUID;

interface SpringDataCommunicationRepository extends JpaRepository<CommunicationEntity, UUID> {
    List<CommunicationEntity> findByRecipientGroupInOrderByCreatedAtDesc(Set<RecipientGroupType> recipientGroups);

    @Query("""
        SELECT DISTINCT c FROM CommunicationEntity c
        LEFT JOIN c.targetOrganizationIds orgId
        WHERE c.recipientGroup = 'ALL_OPTS'
           OR (c.recipientGroup = 'SPECIFIC_OPTS' AND orgId = :orgId)
        ORDER BY c.createdAt DESC
    """)
    List<CommunicationEntity> findForOrganizationOrderByCreatedAtDesc(@Param("orgId") UUID orgId);

    @Query("""
        SELECT DISTINCT c FROM CommunicationEntity c
        LEFT JOIN c.targetOperatorIds operatorId
        WHERE c.recipientGroup = 'ALL_OPERATORS'
           OR (c.recipientGroup = 'SPECIFIC_OPERATORS' AND operatorId = :operatorId)
        ORDER BY c.createdAt DESC
    """)
    List<CommunicationEntity> findForOperatorOrderByCreatedAtDesc(@Param("operatorId") UUID operatorId);
}
