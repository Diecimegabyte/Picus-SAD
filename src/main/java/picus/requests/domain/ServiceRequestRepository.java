package picus.requests.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** K6: letture OPT sempre con organizationId; consultazioni Banco esplicite e separate. */
public interface ServiceRequestRepository {
    ServiceRequest save(ServiceRequest request);
    Optional<ServiceRequest> findByIdAndOrganizationId(UUID id, UUID organizationId);
    List<ServiceRequest> findByOrganizationId(UUID organizationId);
    Optional<ServiceRequest> findByIdForBanco(UUID id);
    List<ServiceRequest> findAllForBanco();
}
