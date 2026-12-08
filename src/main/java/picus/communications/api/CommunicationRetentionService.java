package picus.communications.api;

import java.time.Instant;

/**
 * Operazioni di conservazione esposte dal modulo communications.
 */
public interface CommunicationRetentionService {
    int purgeOlderThan(Instant cutoff);
}
