package picus.communications.domain;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface CommunicationRepository {
    void save(Communication communication);
    Optional<Communication> findById(UUID id);
    List<Communication> findByRecipientGroupIn(Set<RecipientGroupType> recipientGroups);
    List<Communication> findForOrganization(UUID organizationId);
}