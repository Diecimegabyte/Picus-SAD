package picus.identity.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Operazioni di conservazione esposte dal modulo identity.
 */
public interface IdentityRetentionService {
    IdentityRetentionResult anonymizeRevokedAccountsOlderThan(Instant cutoff, Instant now);

    record IdentityRetentionResult(int anonymized, List<UUID> accountIds) {}
}
