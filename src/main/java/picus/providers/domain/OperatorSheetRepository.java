package picus.providers.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Persistenza delle schede operatore, posseduta da providers. L'implementazione JPA è nel livello {@code infrastructure}. */
public interface OperatorSheetRepository {
    Optional<OperatorSheet> findById(UUID id);
    List<OperatorSheet> findAll();
    Optional<OperatorSheet> findByAccountUserId(UUID accountUserId);
    boolean existsById(UUID id);
    OperatorSheet save(OperatorSheet sheet);
    void delete(OperatorSheet sheet);
}
