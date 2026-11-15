package picus.requests.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

/** Adattatore JPA; non viene mai iniettato nei casi d'uso application. */
public interface JpaServiceRequestRepository extends JpaRepository<ServiceRequest, UUID>, ServiceRequestRepository {
    @Override
    @Query("select r from ServiceRequest r where r.id = :id")
    Optional<ServiceRequest> findByIdForBanco(@Param("id") UUID id);

    @Override
    @Query("select r from ServiceRequest r order by r.createdAt, r.id")
    List<ServiceRequest> findAllForBanco();
}
