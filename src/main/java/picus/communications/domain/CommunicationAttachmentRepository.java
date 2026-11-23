package picus.communications.domain;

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

    List<CommunicationAttachment> findByCommunicationIdOrderByUploadedAtAscIdAsc(UUID communicationId);

    List<CommunicationAttachment> findByCommunicationIdInOrderByUploadedAtAscIdAsc(Collection<UUID> communicationIds);
}