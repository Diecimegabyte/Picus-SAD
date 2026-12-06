package picus.audit.api;

import java.time.Instant;

/**
 * Contratto per la cancellazione automatica degli eventi oltre il periodo di conservazione (#173).
 */
public interface AuditRetentionService {

    /**
     * Elimina gli eventi precedenti all'istante limite indicato.
     *
     * @param cutoff istante soglia esclusivo
     * @return numero di record eliminati
     */
    long purgeOlderThan(Instant cutoff);
}