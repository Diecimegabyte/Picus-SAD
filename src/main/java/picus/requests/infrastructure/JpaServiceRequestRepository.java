package picus.requests.infrastructure;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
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

    @Override
    @Query("select r from ServiceRequest r where r.organizationId = :organizationId order by r.createdAt, r.id")
    List<ServiceRequest> findByOrganizationId(@Param("organizationId") UUID organizationId);

    @Override
    default Optional<ServiceRequest> findOldestSubmittedForBanco() {
        return lockSubmittedForBanco(PageRequest.of(0, 1)).stream().findFirst();
    }

    @Override
    @Query("select distinct r from ServiceRequest r join r.proposals p where r.id = :id and p.providerId in :providerIds")
    Optional<ServiceRequest> findByIdWithProposalsOf(@Param("id") UUID id,
                                                     @Param("providerIds") Collection<UUID> providerIds);

    @Override
    @Query("select r from ServiceRequest r join r.proposals p where p.id = r.pendingProposalId "
        + "and p.providerId in :providerIds order by r.createdAt, r.id")
    List<ServiceRequest> findWithOpenProposalTo(@Param("providerIds") Collection<UUID> providerIds);

    @Override
    @Query("select r from ServiceRequest r join r.proposals p where p.status = picus.requests.domain.ProposalStatus.ACCEPTED "
        + "and p.providerId in :providerIds order by r.createdAt, r.id")
    List<ServiceRequest> findWithAcceptedProposalTo(@Param("providerIds") Collection<UUID> providerIds);

    @Override
    @Query("select distinct r from ServiceRequest r join r.proposals p where p.status <> picus.requests.domain.ProposalStatus.PENDING "
        + "and p.providerId in :providerIds order by r.createdAt, r.id")
    List<ServiceRequest> findWithResolvedProposalTo(@Param("providerIds") Collection<UUID> providerIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ServiceRequest r where r.status = picus.requests.domain.RequestStatus.INVIATA order by r.createdAt, r.id")
    List<ServiceRequest> lockSubmittedForBanco(Pageable limit);
}
