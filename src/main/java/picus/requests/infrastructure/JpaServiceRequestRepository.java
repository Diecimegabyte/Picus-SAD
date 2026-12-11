package picus.requests.infrastructure;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.repository.query.Param;
import picus.requests.domain.ProposalStatus;
import picus.requests.domain.ProviderLoad;
import picus.requests.domain.RequestStatus;
import picus.requests.domain.ResolvedProposalPage;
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
    @Query("select r from ServiceRequest r where r.status = picus.requests.domain.RequestStatus.ACCETTATA "
        + "and not exists (select 1 from r.appointments a where a.outcome is null "
        + "or a.outcome = picus.requests.domain.AppointmentOutcome.SVOLTO) "
        + "order by r.resolvedAt, r.id")
    List<ServiceRequest> findAcceptedWithoutAppointmentForBanco();

    @Override
    @Query("select count(r) from ServiceRequest r where r.status = picus.requests.domain.RequestStatus.ACCETTATA "
        + "and not exists (select 1 from r.appointments a where a.outcome is null "
        + "or a.outcome = picus.requests.domain.AppointmentOutcome.SVOLTO)")
    long countAcceptedWithoutAppointmentForBanco();

    @Override
    @Query("select r from ServiceRequest r where r.status in (picus.requests.domain.RequestStatus.INVIATA, "
        + "picus.requests.domain.RequestStatus.IN_LAVORAZIONE) order by r.createdAt, r.id")
    List<ServiceRequest> findOpenForBanco();

    @Override
    default List<ServiceRequest> findLatestForBanco(RequestStatus status, int page, int size) {
        return latestByStatus(status, PageRequest.of(page, size));
    }

    @Query("select r from ServiceRequest r where r.status = :status order by r.createdAt desc, r.id desc")
    List<ServiceRequest> latestByStatus(@Param("status") RequestStatus status, Pageable page);

    @Override
    @Query("select count(r) from ServiceRequest r where r.status = :status")
    long countByStatusForBanco(@Param("status") RequestStatus status);

    @Override
    @Query("select count(distinct r) from ServiceRequest r join r.proposals p where p.id = r.pendingProposalId "
        + "and p.providerId in :providerIds")
    long countWithOpenProposalTo(@Param("providerIds") Collection<UUID> providerIds);

    @Override
    default Optional<UUID> findOldestSubmittedIdForBanco() {
        return submittedIdsForBanco(PageRequest.of(0, 1)).stream().findFirst();
    }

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
    @Query("select distinct r from ServiceRequest r left join fetch r.appointments "
        + "where r.organizationId = :organizationId and r.status = picus.requests.domain.RequestStatus.ACCETTATA")
    List<ServiceRequest> findAcceptedOfOrganizationWithAppointment(@Param("organizationId") UUID organizationId);

    @Override
    @Query("select distinct r from ServiceRequest r join r.proposals p left join fetch r.appointments "
        + "where p.status = picus.requests.domain.ProposalStatus.ACCEPTED and p.providerId in :providerIds")
    List<ServiceRequest> findAcceptedByProvidersWithAppointment(@Param("providerIds") Collection<UUID> providerIds);

    @Override
    @Query("select count(r) from ServiceRequest r where r.status = picus.requests.domain.RequestStatus.INVIATA")
    long countSubmittedForBanco();

    @Override
    default ResolvedProposalPage findResolvedProposalsForBanco(Collection<ProposalStatus> outcomes, int page, int size) {
        Slice<ResolvedProposalPage.Item> slice = resolvedProposals(outcomes, PageRequest.of(page, size));
        return new ResolvedProposalPage(slice.getContent(), slice.hasNext());
    }

    @Override
    default ResolvedProposalPage findResolvedProposalsTo(Collection<UUID> providerIds, Collection<ProposalStatus> outcomes,
                                                        int page, int size) {
        Slice<ResolvedProposalPage.Item> slice = resolvedProposalsTo(providerIds, outcomes, PageRequest.of(page, size));
        return new ResolvedProposalPage(slice.getContent(), slice.hasNext());
    }

    @Query("select new picus.requests.domain.ResolvedProposalPage$Item(r, p) from ServiceRequest r join r.proposals p "
        + "where p.status in :outcomes order by p.resolvedAt desc nulls last, p.id")
    Slice<ResolvedProposalPage.Item> resolvedProposals(@Param("outcomes") Collection<ProposalStatus> outcomes, Pageable page);

    @Query("select new picus.requests.domain.ResolvedProposalPage$Item(r, p) from ServiceRequest r join r.proposals p "
        + "where p.status in :outcomes and p.providerId in :providerIds order by p.resolvedAt desc nulls last, p.id")
    Slice<ResolvedProposalPage.Item> resolvedProposalsTo(@Param("providerIds") Collection<UUID> providerIds,
                                                         @Param("outcomes") Collection<ProposalStatus> outcomes, Pageable page);

    @Query("select r.id from ServiceRequest r where r.status = picus.requests.domain.RequestStatus.INVIATA order by r.createdAt, r.id")
    List<UUID> submittedIdsForBanco(Pageable limit);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ServiceRequest r where r.status = picus.requests.domain.RequestStatus.INVIATA order by r.createdAt, r.id")
    List<ServiceRequest> lockSubmittedForBanco(Pageable limit);

    /** Raw JPQL projection: returns List of Object[] {providerId, count}. */
    @Query("select p.providerId, count(p) from ServiceRequest r join r.proposals p "
        + "where p.status = picus.requests.domain.ProposalStatus.ACCEPTED "
        + "and p.providerId in :providerIds group by p.providerId")
    List<Object[]> countAcceptedByProviderIdRaw(@Param("providerIds") Collection<UUID> providerIds);

    @Override
    default Map<UUID, Long> countAcceptedProposalsByProviderId(Collection<UUID> providerIds) {
        if (providerIds == null || providerIds.isEmpty()) { return Map.of(); }
        return countAcceptedByProviderIdRaw(providerIds).stream()
            .collect(Collectors.toMap(row -> (UUID) row[0], row -> (Long) row[1]));
    }

    /** Raw JPQL projection: returns List of Object[] {providerId, accepted, pending}. */
    @Query("select p.providerId, "
        + "sum(case when p.status = picus.requests.domain.ProposalStatus.ACCEPTED then 1 else 0 end), "
        + "sum(case when p.status = picus.requests.domain.ProposalStatus.PENDING then 1 else 0 end) "
        + "from ServiceRequest r join r.proposals p where p.providerId in :providerIds "
        + "and (p.status = picus.requests.domain.ProposalStatus.PENDING "
        + "or (p.status = picus.requests.domain.ProposalStatus.ACCEPTED and p.resolvedAt >= :from and p.resolvedAt < :to)) "
        + "group by p.providerId")
    List<Object[]> loadByProviderIdRaw(@Param("providerIds") Collection<UUID> providerIds,
                                       @Param("from") Instant from, @Param("to") Instant to);

    @Override
    default Map<UUID, ProviderLoad> loadByProviderId(Collection<UUID> providerIds, Instant from, Instant to) {
        if (providerIds == null || providerIds.isEmpty()) { return Map.of(); }
        return loadByProviderIdRaw(providerIds, from, to).stream().collect(Collectors.toMap(row -> (UUID) row[0],
            row -> new ProviderLoad(((Number) row[1]).longValue(), ((Number) row[2]).longValue())));
    }

    /** Raw JPQL projection: returns List of Object[] {organizationId, count}. */
    @Query("select r.organizationId, count(r) from ServiceRequest r "
        + "where r.createdAt >= :from and r.createdAt < :to group by r.organizationId")
    List<Object[]> countCreatedByOrganizationRaw(@Param("from") Instant from, @Param("to") Instant to);

    /** Raw JPQL projection: returns List of Object[] {organizationId, count}. */
    @Query("select r.organizationId, count(r) from ServiceRequest r "
        + "where r.status = picus.requests.domain.RequestStatus.ACCETTATA "
        + "and r.resolvedAt >= :from and r.resolvedAt < :to group by r.organizationId")
    List<Object[]> countAcceptedByOrganizationRaw(@Param("from") Instant from, @Param("to") Instant to);

    @Override
    default Map<UUID, Long> countCreatedByOrganization(Instant from, Instant to) {
        return countCreatedByOrganizationRaw(from, to).stream()
            .collect(Collectors.toMap(row -> (UUID) row[0], row -> (Long) row[1]));
    }

    @Override
    default Map<UUID, Long> countAcceptedByOrganization(Instant from, Instant to) {
        return countAcceptedByOrganizationRaw(from, to).stream()
            .collect(Collectors.toMap(row -> (UUID) row[0], row -> (Long) row[1]));
    }
}
