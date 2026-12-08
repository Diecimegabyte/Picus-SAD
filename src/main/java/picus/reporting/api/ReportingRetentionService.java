package picus.reporting.api;

import java.time.Instant;
import java.util.Collection;
import java.util.UUID;

/**
 * Operazioni di conservazione esposte dal modulo reporting.
 */
public interface ReportingRetentionService {
    ReportingRetentionSummary purgeOlderThan(Instant sheetsCutoff, Instant sectionCutoff, Instant now);
    ReportingRetentionSummary purgeAccountDataOlderThan(
            Collection<UUID> accountIds, Instant sheetsCutoff, Instant now);

    record ReportingRetentionSummary(int draftsDeleted, int submittedAnonymized, int sectionOneDeleted) {}
}
