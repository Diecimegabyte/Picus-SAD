package picus.requests.infrastructure;

import static org.assertj.core.api.Assertions.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.OptimisticLockException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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

    @ParameterizedTest @ValueSource(booleans = {true, false})
    void operatorAcceptanceAndBancoRefusalCannotOverwriteEachOther(boolean operatorWins) {
        UUID requestId = create(true);
        var appointment = new Appointment(java.time.Instant.now().plusSeconds(86400), "Sede PICUS");
        try (EntityManager first = factory.createEntityManager(); EntityManager second = factory.createEntityManager()) {
            first.getTransaction().begin(); second.getTransaction().begin();
            try {
                var one = first.find(ServiceRequest.class, requestId);
                var two = second.find(ServiceRequest.class, requestId);
                one.getProposals(); two.getProposals();
                UUID proposalId = one.getPendingProposalId();
                if (operatorWins) {
                    one.acceptByOperator(proposalId, appointment);
                    two.recordProviderRefusal(proposalId);
                } else {
                    one.recordProviderRefusal(proposalId);
                    two.acceptByOperator(proposalId, appointment);
                }
                first.getTransaction().commit();
                assertThatThrownBy(second::flush).isInstanceOf(OptimisticLockException.class);
                second.getTransaction().rollback();
                try (EntityManager check = factory.createEntityManager()) {
                    var stored = check.find(ServiceRequest.class, requestId);
                    assertThat(stored.getStatus()).isEqualTo(operatorWins ? RequestStatus.ACCETTATA : RequestStatus.IN_LAVORAZIONE);
                    assertThat(stored.getProposals().getFirst().getStatus()).isEqualTo(operatorWins ? ProposalStatus.ACCEPTED : ProposalStatus.REFUSED);
                    assertThat(stored.acceptedAppointment() != null).isEqualTo(operatorWins);
                }
            } finally {
                if (first.getTransaction().isActive()) { first.getTransaction().rollback(); }
                if (second.getTransaction().isActive()) { second.getTransaction().rollback(); }
            }
        }
    }
}
