package picus.requests.infrastructure;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import picus.requests.domain.OutcomeNotification;
import picus.requests.domain.OutcomeNotificationRepository;

/** Persistenza locale delle notifiche degli esiti e dello stato di consultazione. */
public interface JpaOutcomeNotificationRepository extends JpaRepository<OutcomeNotification, UUID>, OutcomeNotificationRepository { }
