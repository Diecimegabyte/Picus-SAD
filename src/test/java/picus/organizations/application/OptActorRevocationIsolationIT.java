package picus.organizations.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:opt-actor-revocation-isolation-it")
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
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        username,
                        "password",
                        List.of(new SimpleGrantedAuthority("ROLE_" + role))));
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

        CountDownLatch revokeLockedAccount = new CountDownLatch(1);
        CountDownLatch commitRevoke = new CountDownLatch(1);

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            // Thread 1 (Amministratore): esegue revoke (acquisendo il lock pessimistico su UserAccount)
            // ma attende prima del commit, così la prima lettura dell'OPT vede ancora l'account attivo
            // mentre l'acquisizione del lock dell'OPT resta in attesa del commit della revoca.
            Future<?> revokeFuture = pool.submit(() -> {
                asUser("amministratore-account", "AMMINISTRATORE_ACCOUNT");
                try {
                    newTx().executeWithoutResult(status -> {
                        accountAdmin.revoke(accountId);
                        revokeLockedAccount.countDown();
                        try {
                            assertThat(commitRevoke.await(10, TimeUnit.SECONDS)).isTrue();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            throw new IllegalStateException(e);
                        }
                    });
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });

            assertThat(revokeLockedAccount.await(5, TimeUnit.SECONDS)).isTrue();

            // Thread 2 (OPT): avvia la transazione di invio, esegue la prima lettura (vede active=true)
            // e si blocca in attesa del lock pessimistico su UserAccount.
            Future<Throwable> submitErrorFuture = pool.submit(() -> {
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

            // Attende che il thread OPT abbia superato la prima lettura e sia in attesa sul lock DB
            Thread.sleep(200);
            commitRevoke.countDown();

            revokeFuture.get(10, TimeUnit.SECONDS);
            Throwable submitError = submitErrorFuture.get(10, TimeUnit.SECONDS);
            assertThat(submitError).isInstanceOf(AccessDeniedException.class);
        }

        assertThat(proposals.findFirstByOrganizationIdAndStatusOrderByRequestedAtDesc(orgId, ProposalStatus.IN_ATTESA))
                .isEmpty();
    }
}