package picus.communications.application;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/**
 * Metadati di sola lettura di un allegato associato a una comunicazione (US-13).
 * Non contiene i byte del file, così gli elenchi delle comunicazioni restano leggeri.
 */
public record AttachmentMetadata(
        UUID id,
        UUID communicationId,
        String fileName,
        String contentType,
        long sizeBytes,
        Instant uploadedAt) {

    /**
     * Dimensione leggibile per l'interfaccia utente (es. {@code 420 KB} o {@code 2.4 MB}).
     */
    public String formattedSize() {
        if (sizeBytes < 1024) {
            return sizeBytes + " B";
        }
        double kb = sizeBytes / 1024.0;
        if (kb < 1024.0) {
            return String.format(Locale.ROOT, "%.0f KB", kb);
        }
        return String.format(Locale.ROOT, "%.1f MB", kb / 1024.0);
    }
}