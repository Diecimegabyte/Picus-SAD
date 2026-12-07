package picus.requests.infrastructure;

import static org.assertj.core.api.Assertions.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.OptimisticLockException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import picus.requests.domain.*;

/** Transazioni distinte: il controllo non si limita a due chiamate sequenziali sulla stessa entità. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:proposal-concurrency")
class ProposalConcurrencyTests {
    @Autowired EntityManagerFactory factory;

    UUID create(boolean pending) {
        try (EntityManager em = factory.createEntityManager()) {
            em.getTransaction().begin();
            var request = new ServiceRequest(UUID.randomUUID(), UUID.randomUUID(), RecipientType.SINGOLO, "Bisogno di sostegno");
            request.takeCharge();
            if (pending) { request.proposeToProvider(UUID.randomUUID()); }
            em.persist(request);
            em.getTransaction().commit();
            return request.getId();
        }
    }

    @Test void concurrentBancoUsersCannotOpenTwoProposals() {
        UUID requestId = create(false);
        try (EntityManager first = factory.createEntityManager(); EntityManager second = factory.createEntityManager()) {
            first.getTransaction().begin(); second.getTransaction().begin();
            try {
                var one = first.find(ServiceRequest.class, requestId);
                var two = second.find(ServiceRequest.class, requestId);
                one.getProposals(); two.getProposals();
                UUID winner = one.proposeToProvider(UUID.randomUUID());
                two.proposeToProvider(UUID.randomUUID());
                first.getTransaction().commit();
                assertThatThrownBy(second::flush).isInstanceOf(OptimisticLockException.class);
                second.getTransaction().rollback();
                try (EntityManager check = factory.createEntityManager()) {
                    var stored = check.find(ServiceRequest.class, requestId);
                    assertThat(stored.getPendingProposalId()).isEqualTo(winner);
                    assertThat(stored.getProposals()).hasSize(1);
                }
            } finally {
                if (first.getTransaction().isActive()) { first.getTransaction().rollback(); }
                if (second.getTransaction().isActive()) { second.getTransaction().rollback(); }
            }
        }
    }

    /** US-36, criterio 10: due accettazioni con appuntamento della stessa proposta, ne resta una con un solo appuntamento. */
    @Test void concurrentAcceptancesKeepOneAppointment() {
        UUID requestId = create(true);
        java.time.Instant now = java.time.Instant.now();
        try (EntityManager first = factory.createEntityManager(); EntityManager second = factory.createEntityManager()) {
            first.getTransaction().begin(); second.getTransaction().begin();
            try {
                var one = first.find(ServiceRequest.class, requestId);
                var two = second.find(ServiceRequest.class, requestId);
                one.getProposals(); two.getProposals();
                UUID proposalId = one.getPendingProposalId();
                one.recordAcceptance(proposalId, picus.requests.TestAppointments.valid(), UUID.randomUUID(), now);
                two.recordAcceptance(proposalId, picus.requests.TestAppointments.valid(), UUID.randomUUID(), now);
                first.getTransaction().commit();
                assertThatThrownBy(second::flush).isInstanceOf(OptimisticLockException.class);
                second.getTransaction().rollback();
                try (EntityManager check = factory.createEntityManager()) {
                    var stored = check.find(ServiceRequest.class, requestId);
                    assertThat(stored.getStatus()).isEqualTo(RequestStatus.ACCETTATA);
                    assertThat(stored.getAppointment()).isPresent();
                    assertThat(check.createQuery("select count(a) from Appointment a", Long.class).getSingleResult())
                        .isEqualTo(1L);
                }
            } finally {
                if (first.getTransaction().isActive()) { first.getTransaction().rollback(); }
                if (second.getTransaction().isActive()) { second.getTransaction().rollback(); }
            }
        }
    }

    /** Due operatori del Banco che fissano insieme l'appuntamento di una richiesta già accettata: vince il primo (US-42). */
    @Test void concurrentSchedulingKeepsOneAppointment() {
        UUID requestId = create(true);
        java.time.Instant now = java.time.Instant.now();
        try (EntityManager setup = factory.createEntityManager()) {
            setup.getTransaction().begin();
            var request = setup.find(ServiceRequest.class, requestId);
            request.recordAcceptance(request.getPendingProposalId());
            setup.getTransaction().commit();
        }
        try (EntityManager first = factory.createEntityManager(); EntityManager second = factory.createEntityManager()) {
            first.getTransaction().begin(); second.getTransaction().begin();
            try {
                var one = first.find(ServiceRequest.class, requestId);
                var two = second.find(ServiceRequest.class, requestId);
                one.getAppointment(); two.getAppointment();
                one.scheduleAppointment(picus.requests.TestAppointments.valid(), UUID.randomUUID(), now);
                two.scheduleAppointment(picus.requests.TestAppointments.valid(), UUID.randomUUID(), now);
                first.getTransaction().commit();
                assertThatThrownBy(second::flush).isInstanceOf(OptimisticLockException.class);
                second.getTransaction().rollback();
            } finally {
                if (first.getTransaction().isActive()) { first.getTransaction().rollback(); }
                if (second.getTransaction().isActive()) { second.getTransaction().rollback(); }
            }
        }
    }

    @Test void concurrentRepliesCannotOverwriteTheFirstRecordedOutcome() {
        UUID requestId = create(true);
        try (EntityManager first = factory.createEntityManager(); EntityManager second = factory.createEntityManager()) {
            first.getTransaction().begin(); second.getTransaction().begin();
            try {
                var one = first.find(ServiceRequest.class, requestId);
                var two = second.find(ServiceRequest.class, requestId);
                one.getProposals(); two.getProposals();
                UUID proposalId = one.getPendingProposalId();
                one.recordProviderRefusal(proposalId);
                two.recordAcceptance(proposalId);
                first.getTransaction().commit();
                assertThatThrownBy(second::flush).isInstanceOf(OptimisticLockException.class);
                second.getTransaction().rollback();
                try (EntityManager check = factory.createEntityManager()) {
                    var stored = check.find(ServiceRequest.class, requestId);
                    assertThat(stored.getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
                    assertThat(stored.getPendingProposalId()).isNull();
                    assertThat(stored.getProposals().getFirst().getStatus()).isEqualTo(ProposalStatus.REFUSED);
                }
            } finally {
                if (first.getTransaction().isActive()) { first.getTransaction().rollback(); }
                if (second.getTransaction().isActive()) { second.getTransaction().rollback(); }
            }
        }
    }
}
