package picus.requests.infrastructure;

import static org.assertj.core.api.Assertions.*;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import picus.identity.api.*;
import picus.requests.application.RequestNotFoundException;
import picus.requests.application.RequestService;
import picus.requests.domain.*;

/** Contratto comune: stesso caso d'uso, vere transazioni e lock su H2 e PostgreSQL. */
public abstract class AbstractFifoContract {
    @Autowired EntityManager em;
    @Autowired TransactionTemplate tx;
    @Autowired ServiceRequestRepository repository;
    @Autowired RequestService service;
    @MockitoBean IdentityQueryService identity;
    final List<UUID> fixtures = new ArrayList<>();
    static final Instant CREATED = Instant.parse("2026-01-01T12:00:00Z");

    @BeforeEach void bancoIdentity() {
        org.mockito.Mockito.when(identity.currentUser()).thenReturn(new CurrentUser(UUID.randomUUID(),
            "banco-spike", UserRole.OPERATORE_BANCO, null));
    }

    @AfterEach void removeOnlyOwnFixtures() {
        tx.executeWithoutResult(status -> {
            for (UUID id : fixtures) {
                var request = em.find(ServiceRequest.class, id);
                if (request != null) em.remove(request);
            }
            em.flush();
        });
    }

    UUID fixture(Instant created, UUID fixedId) {
        UUID id = tx.execute(status -> {
            var request = new ServiceRequest(UUID.randomUUID(), UUID.randomUUID(), RecipientType.SINGOLO, "Prova FIFO fittizia");
            em.persist(request); em.flush();
            UUID result = fixedId == null ? request.getId() : fixedId;
            // Solo fixture: stabilisce data/UUID senza setter nel modello di produzione.
            em.createNativeQuery("update service_requests set created_at = :created, id = :fixed where id = :old")
                .setParameter("created", created).setParameter("fixed", result).setParameter("old", request.getId()).executeUpdate();
            em.clear(); return result;
        });
        fixtures.add(id); return id;
    }

    RequestStatus state(UUID id) { return tx.execute(status -> em.find(ServiceRequest.class, id).getStatus()); }

    @Test void tiesUseTheSameUuidOrderInTheQueueAndInTakeCharge() {
        UUID low = fixture(CREATED, UUID.fromString("00000000-0000-0000-0000-000000000001"));
        UUID high = fixture(CREATED, UUID.fromString("80000000-0000-0000-0000-000000000001"));
        assertThat(service.listForBanco().stream().filter(r -> r.status() == RequestStatus.INVIATA).map(r -> r.id()))
            .containsExactly(low, high);
        // La lettura senza lock del dettaglio Banco vede la stessa testa della presa in carico.
        assertThat(repository.findOldestSubmittedIdForBanco()).contains(low);
        assertThatThrownBy(() -> service.takeCharge(high)).isInstanceOf(IllegalStateException.class);
        assertThat(state(high)).isEqualTo(RequestStatus.INVIATA);
        service.takeCharge(low); service.takeCharge(high);
        assertThat(state(low)).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        assertThat(state(high)).isEqualTo(RequestStatus.IN_LAVORAZIONE);
    }

    @Test void workingAndClosedOlderRequestsDoNotBlockTheFirstSubmittedOne() {
        UUID closed = fixture(CREATED, null), working = fixture(CREATED.plusSeconds(1), null);
        UUID pending = fixture(CREATED.plusSeconds(2), null);
        tx.executeWithoutResult(status -> {
            var one = em.find(ServiceRequest.class, closed); one.takeCharge(); one.reject("Chiusura fittizia");
            em.find(ServiceRequest.class, working).takeCharge();
        });
        service.takeCharge(pending);
        assertThat(state(pending)).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        assertThat(state(closed)).isEqualTo(RequestStatus.RIFIUTATA);
        assertThatThrownBy(() -> service.takeCharge(pending)).isInstanceOf(IllegalStateException.class);
    }

    @Test void latestClosedAreLimitedNewestFirstAndCountedInFull() {
        long before = repository.countByStatusForBanco(RequestStatus.RIFIUTATA);
        // Date future: più recenti di qualunque altra pratica rimasta nel database del contesto.
        Instant future = Instant.parse("2099-01-01T00:00:00Z");
        List<UUID> ids = List.of(fixture(future, null), fixture(future.plusSeconds(1), null), fixture(future.plusSeconds(2), null));
        tx.executeWithoutResult(status -> ids.forEach(id -> {
            var r = em.find(ServiceRequest.class, id); r.takeCharge(); r.reject("Chiusura fittizia");
        }));
        assertThat(repository.findLatestForBanco(RequestStatus.RIFIUTATA, 0, 2)).extracting(ServiceRequest::getId)
            .containsExactly(ids.get(2), ids.get(1));
        assertThat(repository.findLatestForBanco(RequestStatus.RIFIUTATA, 1, 2)).extracting(ServiceRequest::getId)
            .startsWith(ids.get(0));
        assertThat(repository.countByStatusForBanco(RequestStatus.RIFIUTATA)).isEqualTo(before + 3);
        assertThat(repository.findOpenForBanco()).extracting(ServiceRequest::getId).doesNotContainAnyElementsOf(ids);
    }

    @Test void absentRequestRemainsNotFoundEvenWithAQueue() {
        fixture(CREATED, null);
        assertThatThrownBy(() -> service.takeCharge(UUID.randomUUID())).isInstanceOf(RequestNotFoundException.class);
    }

    @Test void laterRequestWaitsForTheOldestTransactionToCommit() throws Exception { contend(false, false); }
    @Test void twoTransactionsCannotTakeTheSameRequestTwice() throws Exception { contend(false, true); }
    @Test void rollbackKeepsTheOldestAheadOfTheSecondRequest() throws Exception { contend(true, false); }

    void contend(boolean rollback, boolean sameRequest) throws Exception {
        UUID first = fixture(CREATED, null), second = fixture(CREATED.plusSeconds(1), null);
        var locked = new CountDownLatch(1); var release = new CountDownLatch(1); var attempted = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            var one = executor.submit(() -> tx.executeWithoutResult(status -> {
                assertThat(repository.findOldestSubmittedForBanco().orElseThrow().getId()).isEqualTo(first);
                locked.countDown();
                await(release);
                service.takeCharge(first);
                if (rollback) status.setRollbackOnly();
            }));
            try {
                assertThat(locked.await(5, TimeUnit.SECONDS)).isTrue();
                var two = executor.submit(() -> {
                    attempted.countDown();
                    try { service.takeCharge(sameRequest ? first : second); return "ok"; }
                    catch (IllegalStateException conflict) { return "conflict"; }
                });
                assertThat(attempted.await(5, TimeUnit.SECONDS)).isTrue();
                assertThatThrownBy(() -> two.get(300, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
                release.countDown();
                one.get(8, TimeUnit.SECONDS);
                assertThat(two.get(8, TimeUnit.SECONDS)).isEqualTo(rollback || sameRequest ? "conflict" : "ok");
                assertThat(state(first)).isEqualTo(rollback ? RequestStatus.INVIATA : RequestStatus.IN_LAVORAZIONE);
                assertThat(state(second)).isEqualTo(!rollback && !sameRequest ? RequestStatus.IN_LAVORAZIONE : RequestStatus.INVIATA);
            } finally { release.countDown(); }
        }
    }

    static void await(CountDownLatch latch) {
        try {
            if (!latch.await(8, TimeUnit.SECONDS)) throw new IllegalStateException("Timeout della prova di concorrenza");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt(); throw new IllegalStateException("Prova interrotta", interrupted);
        }
    }
}
