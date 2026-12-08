package picus.requests.application;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.requests.api.RequestRetentionService;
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
    public int purgeResolvedOlderThan(Instant cutoff) {
        List<ServiceRequest> requests = entityManager.createQuery(
                        "select r from ServiceRequest r where r.resolvedAt < :cutoff",
                        ServiceRequest.class)
                .setParameter("cutoff", cutoff)
                .getResultList();
        for (ServiceRequest request : requests) {
            OutcomeNotification notification = entityManager.find(OutcomeNotification.class, request.getId());
            if (notification != null) {
                entityManager.remove(notification);
            }
            entityManager.remove(request);
        }
        return requests.size();
    }
}
