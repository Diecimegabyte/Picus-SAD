package picus.communications.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Contratto di persistenza per i gruppi di destinatari (regola 3 di module view).
 */
public interface RecipientGroupRepository {

    Optional<RecipientGroup> findById(UUID id);

    List<RecipientGroup> findAll();

    List<RecipientGroup> findByTargetType(RecipientGroupTarget targetType);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);

    RecipientGroup save(RecipientGroup group);

    void delete(RecipientGroup group);
}
