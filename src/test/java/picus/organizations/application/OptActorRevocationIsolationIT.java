package picus.organizations.application;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import picus.identity.application.AccountAdministrationService;
import picus.identity.application.NewOptAccount;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;
import picus.organizations.domain.OrganizationChangeProposalRepository;
import picus.organizations.domain.ProposalStatus;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:opt-actor-revocation-isolation-it;LOCK_TIMEOUT=10000")
class OptActorRevocationIsolationIT {

    @Autowired
    private OptChangeProposalService proposalService;

    @Autowired
    private AccountAdministrationService accountAdmin;

    @Autowired
    private UserAccountRepository userAccounts;

    @Autowired
    private OrganizationChangeProposalRepository proposals;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private TransactionTemplate newTx() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return tx;
    }

    private static void asUser(String username, String role) {
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(
                username,
                "password",
                List.of(new SimpleGrantedAuthority("ROLE_" + role))));
        SecurityContextHolder.setContext(context);
    }

    private long blockedSessions() {
        Long count = jdbc.queryForObject(
                "select count(*) from information_schema.sessions where blocker_id is not null",
                Long.class);
        return count == null ? 0L : count;
    }

    private void awaitBlockedSession(CompletableFuture<?> submitFuture) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        while (blockedSessions() == 0) {
            assertThat(submitFuture)
                    .as("l'invio della proposta è terminato senza aspettare il lock della revoca")
                    .isNotDone();
            assertThat(System.nanoTime())
                    .as("nessuna sessione bloccata sul database entro 20 secondi")
                    .isLessThan(deadline);
            Thread.sleep(10);
        }
    }

    @Test
    void revocaCompletataTraPrimaLetturaNellaTransazioneDiInvioELockBloccaProposta() throws Exception {
        String username = "opt-real-race-" + UUID.randomUUID().toString().substring(0, 8);
        asUser("amministratore-account", "AMMINISTRATORE_ACCOUNT");
        UUID accountId = newTx().execute(status -> accountAdmin.createOptAccount(new NewOptAccount(
                username,
                username + "@example.test",
                "PasswordSicura1!",
                "OPT Isolamento Reale",
                "063049",
                "Via Roma 10",
                "CF" + UUID.randomUUID().toString().substring(0, 8),
                "Mario Rossi")));
        UserAccount created = userAccounts.findById(accountId).orElseThrow();
        UUID orgId = created.getOrganizationId();

        var revokeHoldsLock = new CountDownLatch(1);
        var commitRevoke = new CountDownLatch(1);

        // Thread 1 (Amministratore): esegue revoke e flusha sul DB per trattenere il lock di riga su UserAccount
        // finché la transazione di invio dell'OPT non ha superato la prima lettura ed è ferma sul lock DB.
        CompletableFuture<Void> revokeFuture = CompletableFuture.runAsync(() -> {
            asUser("amministratore-account", "AMMINISTRATORE_ACCOUNT");
            try {
                newTx().executeWithoutResult(status -> {
                    accountAdmin.revoke(accountId);
                    entityManager.flush();
                    revokeHoldsLock.countDown();
                    try {
                        assertThat(commitRevoke.await(30, TimeUnit.SECONDS)).isTrue();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException(e);
                    }
                });
            } finally {
                SecurityContextHolder.clearContext();
            }
        });

        CompletableFuture.anyOf(
                revokeFuture,
                CompletableFuture.runAsync(() -> {
                    try {
                        assertThat(revokeHoldsLock.await(30, TimeUnit.SECONDS)).isTrue();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException(e);
                    }
                })).get(30, TimeUnit.SECONDS);
        if (revokeFuture.isCompletedExceptionally()) {
            revokeFuture.join();
        }
        assertThat(blockedSessions()).isZero();

        // Thread 2 (OPT): avvia la transazione di invio, legge l'account ancora attivo (non ancora committato)
        // e resta bloccato in attesa del lock pessimistico su UserAccount.
        CompletableFuture<Throwable> submitErrorFuture = CompletableFuture.supplyAsync(() -> {
            asUser(username, "OPERATORE_OPT");
            try {
                proposalService.proposeUpdate("Via Nuova 99", "Giulia Bianchi", null);
                return null;
            } catch (Throwable t) {
                return t;
            } finally {
                SecurityContextHolder.clearContext();
            }
        });

        awaitBlockedSession(submitErrorFuture);
        assertThat(submitErrorFuture).as("l'invio aspetta il commit della revoca").isNotDone();

        commitRevoke.countDown();
        revokeFuture.get(30, TimeUnit.SECONDS);
        Throwable submitError = submitErrorFuture.get(30, TimeUnit.SECONDS);
        assertThat(submitError).isInstanceOf(AccessDeniedException.class);

        assertThat(proposals.findFirstByOrganizationIdAndStatusOrderByRequestedAtDesc(orgId, ProposalStatus.IN_ATTESA))
                .isEmpty();
    }
}