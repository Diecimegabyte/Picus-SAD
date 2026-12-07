package picus.requests.infrastructure;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import picus.requests.domain.AppointmentNotification;
import picus.requests.domain.AppointmentNotificationRepository;

/** Persistenza delle notifiche degli appuntamenti (US-42) e del loro stato di consultazione. */
public interface JpaAppointmentNotificationRepository
        extends JpaRepository<AppointmentNotification, UUID>, AppointmentNotificationRepository {
    @Override
    @Query("select count(n) from AppointmentNotification n where n.organizationId = :organizationId"
        + " and not exists (select 1 from n.seenAtByUser s where key(s) = :userId)")
    long countUnseenByOrganization(@Param("organizationId") UUID organizationId, @Param("userId") UUID userId);

    @Override
    @Query("select count(n) from AppointmentNotification n where n.accountId = :accountId"
        + " and not exists (select 1 from n.seenAtByUser s where key(s) = :userId)")
    long countUnseenByAccount(@Param("accountId") UUID accountId, @Param("userId") UUID userId);
}
