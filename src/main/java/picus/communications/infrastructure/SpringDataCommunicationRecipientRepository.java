package picus.communications.infrastructure;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import picus.communications.domain.CommunicationRecipient;
import picus.communications.domain.CommunicationRecipientRepository;

/**
 * Adattatore Spring Data JPA delle righe destinatario (ADR-010 §1), come gli altri repository del progetto.
 */
interface SpringDataCommunicationRecipientRepository
        extends JpaRepository<CommunicationRecipient, UUID>, CommunicationRecipientRepository {

    @Override
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        UPDATE CommunicationRecipient r
           SET r.openedAt = :openedAt, r.openedByAccountId = :accountId
         WHERE r.id = :id AND r.openedAt IS NULL
    """)
    int markOpened(@Param("id") UUID recipientRowId, @Param("openedAt") Instant openedAt,
            @Param("accountId") UUID accountId);

    @Override
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        UPDATE CommunicationRecipient r
           SET r.confirmedAt = :confirmedAt, r.confirmedByAccountId = :accountId
         WHERE r.id = :id AND r.confirmedAt IS NULL
    """)
    int markConfirmed(@Param("id") UUID recipientRowId, @Param("confirmedAt") Instant confirmedAt,
            @Param("accountId") UUID accountId);
}
