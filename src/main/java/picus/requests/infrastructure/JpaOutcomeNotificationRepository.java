package picus.requests.infrastructure;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import picus.requests.domain.OutcomeNotification;
import picus.requests.domain.OutcomeNotificationRepository;

/** Persistenza locale delle notifiche degli esiti e dello stato di consultazione. */
public interface JpaOutcomeNotificationRepository
        extends JpaRepository<OutcomeNotification, UUID>, OutcomeNotificationRepository {

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<OutcomeNotification> findLockedByOrganizationId(UUID organizationId);

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<OutcomeNotification> findLockedByRequestIdAndOrganizationId(UUID requestId, UUID organizationId);

    @Override
    @Query("select n from OutcomeNotification n where exists (select 1 from n.seenAtByUser s where key(s) = :userId)")
    List<OutcomeNotification> listBySeenUserId(@Param("userId") UUID userId);

    @Override
    @Query("select count(n) from OutcomeNotification n where n.organizationId = :organizationId"
            + " and not exists (select 1 from n.seenAtByUser s where key(s) = :userId)")
    long countUnseen(@Param("organizationId") UUID organizationId, @Param("userId") UUID userId);
}