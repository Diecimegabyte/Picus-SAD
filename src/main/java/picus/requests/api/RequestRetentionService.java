package picus.requests.api;

import java.time.Instant;

/**
 * Operazioni di conservazione esposte dal modulo requests.
 */
public interface RequestRetentionService {
    int purgeResolvedOlderThan(Instant cutoff, Instant now);
}
