package picus.requests.infrastructure;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import picus.requests.domain.AppointmentNotification;
import picus.requests.domain.AppointmentNotificationRepository;

/** Persistenza delle notifiche degli appuntamenti (US-42) e del loro stato di consultazione. */
public interface JpaAppointmentNotificationRepository
        extends JpaRepository<AppointmentNotification, UUID>, AppointmentNotificationRepository {
    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<AppointmentNotification> findLockedByOrganizationId(UUID organizationId);

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<AppointmentNotification> findLockedByAccountId(UUID accountId);

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AppointmentNotification> findLockedByIdAndOrganizationId(UUID id, UUID organizationId);

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AppointmentNotification> findLockedByIdAndAccountId(UUID id, UUID accountId);

    @Override
    @Query("select count(n) from AppointmentNotification n where n.organizationId = :organizationId"
        + " and not exists (select 1 from n.seenAtByUser s where key(s) = :userId)")
    long countUnseenByOrganization(@Param("organizationId") UUID organizationId, @Param("userId") UUID userId);

    @Override
    @Query("select count(n) from AppointmentNotification n where n.accountId = :accountId"
        + " and not exists (select 1 from n.seenAtByUser s where key(s) = :userId)")
    long countUnseenByAccount(@Param("accountId") UUID accountId, @Param("userId") UUID userId);

    @Override
    @Query("select n from AppointmentNotification n where n.accountId = :accountId"
        + " or exists (select 1 from n.seenAtByUser s where key(s) = :accountId) order by n.createdAt, n.id")
    List<AppointmentNotification> listForAccountData(@Param("accountId") UUID accountId);
}
