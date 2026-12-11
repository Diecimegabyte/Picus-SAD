package picus.organizations.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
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
import picus.organizations.api.OptActorContextProvider;
import picus.organizations.domain.OrganizationChangeProposalRepository;
import picus.organizations.domain.ProposalStatus;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:opt-actor-revocation-isolation-it")
class OptActorRevocationIsolationIT {

    @Autowired
    private OptChangeProposalService proposalService;

    @Autowired
    private OptActorContextProvider realActorContext;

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
    void revocaCompletataTraPrimaLetturaELockBloccaPropostaConAdattatoreReale() {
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

        // 1. Prima lettura come operatore OPT (simula la lettura precedente alla revoca)
        asUser(username, "OPERATORE_OPT");
        assertThat(realActorContext.currentAccountId()).contains(accountId);
        assertThat(realActorContext.currentOptOrganizationId()).contains(orgId);

        // 2. Un amministratore revoca l'account prima che la transazione di proposta acquisisca il lock
        newTx().executeWithoutResult(status -> {
            asUser("amministratore-account", "AMMINISTRATORE_ACCOUNT");
            try {
                accountAdmin.revoke(accountId);
            } finally {
                asUser(username, "OPERATORE_OPT");
            }
        });

        // 3. L'invio della proposta usa il bean reale con REQUIRES_NEW + lock pessimistico e viene respinto
        assertThatThrownBy(() -> proposalService.proposeUpdate("Via Nuova 99", "Giulia Bianchi", null))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(proposals.findFirstByOrganizationIdAndStatusOrderByRequestedAtDesc(orgId, ProposalStatus.IN_ATTESA))
                .isEmpty();
    }
}