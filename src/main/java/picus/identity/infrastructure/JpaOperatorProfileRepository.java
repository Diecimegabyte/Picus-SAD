package picus.identity.infrastructure;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import picus.identity.domain.OperatorProfile;
import picus.identity.domain.OperatorProfileRepository;

/** Implementazione JPA del repository dei profili degli operatori, generata da Spring Data. */
public interface JpaOperatorProfileRepository
        extends JpaRepository<OperatorProfile, UUID>, OperatorProfileRepository {
}
