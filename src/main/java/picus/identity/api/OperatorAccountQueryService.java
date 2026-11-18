package picus.identity.api;

import java.util.Optional;
import java.util.UUID;

/** Identificativi degli account operatori attivi, per collegare i profili erogatore della demo. */
public interface OperatorAccountQueryService {
    Optional<UUID> findActiveAccountId(String username);
}
