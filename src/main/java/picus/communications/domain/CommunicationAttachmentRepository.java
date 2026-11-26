package picus.communications.domain;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Contratto di persistenza degli allegati delle comunicazioni (US-13, ADR-010 §6).
 * L'implementazione JPA si trova nel livello {@code infrastructure}.
 */
public interface CommunicationAttachmentRepository {

    CommunicationAttachment save(CommunicationAttachment attachment);

    Optional<CommunicationAttachment> findByIdAndCommunicationId(UUID id, UUID communicationId);

    List<Summary> findByCommunicationIdOrderByUploadedAtAscIdAsc(UUID communicationId);

    List<Summary> findByCommunicationIdInOrderByUploadedAtAscIdAsc(Collection<UUID> communicationIds);

    /**
     * Metadati di un allegato senza i byte: la query seleziona solo queste colonne. Serve perché
     * {@code @Basic(fetch = LAZY)} sul contenuto non ha effetto senza bytecode enhancement, quindi
     * caricare l'entità per un elenco leggerebbe anche tutti i file.
     */
    interface Summary {
        UUID getId();

        UUID getCommunicationId();

        String getFileName();

        String getContentType();

        long getSizeBytes();

        Instant getUploadedAt();
    }
}