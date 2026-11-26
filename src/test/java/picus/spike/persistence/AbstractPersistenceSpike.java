package picus.spike.persistence;

import static org.assertj.core.api.Assertions.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.OptimisticLockException;
import java.sql.SQLException;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import picus.providers.domain.Provider;
import picus.providers.domain.ProviderKind;
import picus.requests.domain.*;

/** Stesse prove sul modello effettivo, in transazioni reali: H2 e PostgreSQL. */
abstract class AbstractPersistenceSpike {
    @Autowired EntityManagerFactory factory;
    @Autowired DataSource dataSource;
    static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID BETA = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Test void schemaIncludesEveryCurrentEntityAndCollection() throws SQLException {
        Set<String> tables = new TreeSet<>();
        try (var connection = dataSource.getConnection();
             var rows = connection.getMetaData().getTables(null, connection.getSchema(), "%", null)) {
            while (rows.next()) {
                if (java.util.Set.of("TABLE", "BASE TABLE").contains(rows.getString("TABLE_TYPE"))) {
                    tables.add(rows.getString("TABLE_NAME").toLowerCase(java.util.Locale.ROOT));
                }
            }
            assertThat(tables).contains("user_accounts", "password_reset_tokens", "providers", "provider_measures",
                "service_requests", "request_proposals", "request_outcome_notifications", "request_outcome_seen",
                "section_one_reports", "section_one_entries",
                "operator_quarterly_sheets", "operator_quarterly_sheet_categories",
                "operator_quarterly_sheet_network_nodes");
            System.out.printf("SPIKE_DATABASE product=%s version=%s tables=%s%n",
                connection.getMetaData().getDatabaseProductName(), connection.getMetaData().getDatabaseProductVersion(), tables);
        }
    }

    @Test void committedRequestProposalsAndSeenMapCanBeReadFromAnotherEntityManager() {
        UUID user = UUID.randomUUID();
        UUID id;
        try (EntityManager em = factory.createEntityManager()) {
            em.getTransaction().begin();
            var request = new ServiceRequest(ALPHA, UUID.randomUUID(), RecipientType.NUCLEO, "Bisogno fittizio");
            request.takeCharge();
            request.recordProviderRefusal(request.proposeToProvider(UUID.randomUUID()));
            request.recordAcceptance(request.proposeToProvider(UUID.randomUUID()));
            em.persist(request);
            var notification = OutcomeNotification.forRequest(request);
            notification.markSeenBy(user);
            em.persist(notification); em.flush(); id = request.getId();
            em.getTransaction().commit();
        }
        try (EntityManager em = factory.createEntityManager()) {
            var request = em.find(ServiceRequest.class, id);
            assertThat(request.getStatus()).isEqualTo(RequestStatus.ACCETTATA);
            assertThat(request.getProposals()).extracting(RequestProposal::getStatus)
                .containsExactly(ProposalStatus.REFUSED, ProposalStatus.ACCEPTED);
            assertThat(request.getResolvedAt()).isNotNull();
            var notification = em.find(OutcomeNotification.class, id);
            assertThat(notification.getOrganizationId()).isEqualTo(ALPHA);
            assertThat(notification.isUnseenBy(user)).isFalse();
            assertThat(notification.isUnseenBy(UUID.randomUUID())).isTrue();
        }
    }

    @Test void providerUuidAndSeveralOffersSurviveFlushAndClear() {
        UUID providerId = UUID.randomUUID(), first = UUID.randomUUID(), second = UUID.randomUUID();
        try (EntityManager em = factory.createEntityManager()) {
            em.getTransaction().begin();
            em.persist(new Provider(providerId, "Erogatore fittizio spike", ProviderKind.OPT_EROGATRICE,
                "Comune demo", Set.of(first, second)));
            em.getTransaction().commit(); em.clear();
            var provider = em.find(Provider.class, providerId);
            assertThat(provider.getOfferedMeasureIds()).containsExactlyInAnyOrder(first, second);
        }
    }

    @Test void rolledBackGraphDoesNotLeaveRequestProposalsOrNotification() {
        UUID[] id = new UUID[2];
        try (EntityManager em = factory.createEntityManager()) {
            em.getTransaction().begin();
            var request = new ServiceRequest(ALPHA, UUID.randomUUID(), RecipientType.SINGOLO, "Prova rollback");
            request.takeCharge(); id[1] = request.proposeToProvider(UUID.randomUUID()); request.recordAcceptance(id[1]);
            em.persist(request); id[0] = request.getId();
            em.persist(OutcomeNotification.forRequest(request)); em.flush();
            em.getTransaction().rollback(); em.clear();
            assertThat(em.find(ServiceRequest.class, id[0])).isNull();
            assertThat(em.find(OutcomeNotification.class, id[0])).isNull();
            assertThat(em.find(RequestProposal.class, id[1])).isNull();
        }
    }

    @Test void optimisticConflictDoesNotOverwriteTheWinningProposal() {
        UUID id;
        try (EntityManager em = factory.createEntityManager()) {
            em.getTransaction().begin();
            var request = new ServiceRequest(ALPHA, UUID.randomUUID(), RecipientType.SINGOLO, "Prova concorrenza");
            request.takeCharge(); em.persist(request); id = request.getId(); em.getTransaction().commit();
        }
        try (EntityManager first = factory.createEntityManager(); EntityManager second = factory.createEntityManager()) {
            first.getTransaction().begin(); second.getTransaction().begin();
            try {
                var one = first.find(ServiceRequest.class, id);
                var two = second.find(ServiceRequest.class, id);
                UUID winner = one.proposeToProvider(UUID.randomUUID());
                two.proposeToProvider(UUID.randomUUID());
                first.getTransaction().commit();
                assertThatThrownBy(second::flush).isInstanceOf(OptimisticLockException.class);
                second.getTransaction().rollback();
                try (EntityManager check = factory.createEntityManager()) {
                    var stored = check.find(ServiceRequest.class, id);
                    assertThat(stored.getPendingProposalId()).isEqualTo(winner);
                    assertThat(stored.getProposals()).hasSize(1);
                }
            } finally {
                if (first.getTransaction().isActive()) first.getTransaction().rollback();
                if (second.getTransaction().isActive()) second.getTransaction().rollback();
            }
        }
    }
}
