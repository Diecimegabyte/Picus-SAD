package picus.requests.application;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.requests.api.RequestRetentionService;
import picus.requests.domain.AppointmentNotification;
import picus.requests.domain.OutcomeNotification;
import picus.requests.domain.ServiceRequest;

@Service
public class RequestRetentionServiceImpl implements RequestRetentionService {

    private final EntityManager entityManager;

    public RequestRetentionServiceImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public int purgeResolvedOlderThan(Instant cutoff, Instant now) {
        List<ServiceRequest> requests = entityManager.createQuery(
                        "select r from ServiceRequest r where r.resolvedAt < :cutoff",
                        ServiceRequest.class)
                .setParameter("cutoff", cutoff)
                .getResultList();
        List<ServiceRequest> expired = requests.stream()
                .filter(request -> request.getAppointment()
                        .map(appointment -> !appointment.getStartsAt().isAfter(now))
                        .orElse(true))
                .toList();
        if (expired.isEmpty()) {
            return 0;
        }

        List<java.util.UUID> requestIds = expired.stream().map(ServiceRequest::getId).toList();
        List<OutcomeNotification> outcomeNotifications = entityManager.createQuery(
                        "select n from OutcomeNotification n where n.requestId in :requestIds",
                        OutcomeNotification.class)
                .setParameter("requestIds", requestIds)
                .getResultList();
        outcomeNotifications.forEach(entityManager::remove);
        List<AppointmentNotification> appointmentNotifications = entityManager.createQuery(
                        "select n from AppointmentNotification n where n.requestId in :requestIds",
                        AppointmentNotification.class)
                .setParameter("requestIds", requestIds)
                .getResultList();
        appointmentNotifications.forEach(entityManager::remove);

        for (ServiceRequest request : expired) {
            entityManager.remove(request);
        }
        return expired.size();
    }
}
