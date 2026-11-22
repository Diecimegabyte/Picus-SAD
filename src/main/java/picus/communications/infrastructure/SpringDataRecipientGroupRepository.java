package picus.communications.infrastructure;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import picus.communications.domain.RecipientGroup;
import picus.communications.domain.RecipientGroupRepository;

/**
 * Adattatore Spring Data JPA per la persistenza dei gruppi di destinatari.
 */
public interface SpringDataRecipientGroupRepository
        extends JpaRepository<RecipientGroup, UUID>, RecipientGroupRepository {
}
