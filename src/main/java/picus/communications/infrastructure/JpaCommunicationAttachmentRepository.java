package picus.communications.infrastructure;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import picus.communications.domain.CommunicationAttachment;
import picus.communications.domain.CommunicationAttachmentRepository;

/**
 * Adattatore Spring Data JPA per la persistenza degli allegati delle comunicazioni (US-13).
 */
public interface JpaCommunicationAttachmentRepository
        extends JpaRepository<CommunicationAttachment, UUID>, CommunicationAttachmentRepository {
}