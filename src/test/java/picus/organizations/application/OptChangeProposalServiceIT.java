package picus.organizations.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import picus.audit.api.AuditEventType;
import picus.audit.api.AuditEventView;
import picus.audit.application.AuditQueryService;
import picus.identity.api.AccountDataSection;
import picus.identity.api.AccountPrivacyParticipant;
import picus.organizations.api.OptActorContextProvider;
import picus.organizations.api.OptActorContextProvider.LockedOptActor;
import picus.organizations.domain.Organization;
import picus.organizations.domain.OrganizationChangeProposal;
import picus.organizations.domain.OrganizationChangeProposalRepository;
import picus.organizations.domain.OrganizationKind;
import picus.organizations.domain.OrganizationRepository;
import picus.organizations.domain.ProposalStatus;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:opt-proposal-service-it")
class OptChangeProposalServiceIT {

    @Autowired
    private OptChangeProposalService proposalService;

    @Autowired
    private OptRegistryService registryService;

    @Autowired
    private OrganizationRepository organizations;

    @Autowired
    private OrganizationChangeProposalRepository proposals;

    @Autowired
    private AuditQueryService auditQueries;

    @Autowired
    private List<AccountPrivacyParticipant> privacyParticipants;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoBean
    private OptActorContextProvider actorContext;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private TransactionTemplate newTx() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return tx;
    }

    private Organization saveOptInNewTx(String name, String address, String contactPerson, String contacts) {
        return newTx().execute(status -> {
            Organization org = new Organization(
                    name, "063049", "Napoli", address, "CF" + UUID.randomUUID().toString().substring(0, 8), contactPerson, OrganizationKind.OPT);
            if (contacts != null) {
                org.updateSelfServiceDetails(address, contactPerson, contacts, "seed", Instant.now());
            }
            return organizations.save(org);
        });
    }

    private void asUser(String username, String role, UUID organizationId) {
        asUser(username, role, organizationId, UUID.randomUUID(), true);
    }

    private void asUser(String username, String role, UUID organizationId, UUID accountId) {
        asUser(username, role, organizationId, accountId, true);
    }

    private void asUser(String username, String role, UUID organizationId, UUID accountId, boolean activeAccount) {
        setAuth(username, role);
        when(actorContext.currentOptOrganizationId()).thenReturn(Optional.ofNullable(organizationId));
        when(actorContext.currentAccountId()).thenReturn(Optional.ofNullable(accountId));
        if (accountId != null) {
            when(actorContext.lockAccountIfActive(accountId)).thenReturn(activeAccount);
        }
        if (accountId != null && organizationId != null && activeAccount) {
            when(actorContext.lockCurrentOptActorIfActive())
                    .thenReturn(Optional.of(new LockedOptActor(accountId, organizationId)));
        } else {
            when(actorContext.lockCurrentOptActorIfActive()).thenReturn(Optional.empty());
        }
    }

    private static void setAuth(String username, String role) {
        var auth = new UsernamePasswordAuthenticationToken(
                username,
                "password",
                List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    void propostaInAttesaNonCambiaAnagrafica() {
        Organization alpha = saveOptInNewTx("OPT Alpha", "Via Vecchia 1", "Mario Rossi", null);
        asUser("opt.alpha", "OPERATORE_OPT", alpha.getId());

        UUID proposalId = proposalService.proposeUpdate("Via Nuova 99", "Giulia Bianchi", "0811234567");

        Organization reloaded = organizations.findById(alpha.getId()).orElseThrow();
        assertThat(reloaded.getAddress()).isEqualTo("Via Vecchia 1");
        assertThat(reloaded.getContactPerson()).isEqualTo("Mario Rossi");
        assertThat(reloaded.getContacts()).isNull();

        assertThat(proposalService.currentOptProfile().pendingProposal())
                .isPresent()
                .get()
                .extracting(OrganizationChangeProposalView::id, OrganizationChangeProposalView::status)
                .containsExactly(proposalId, ProposalStatus.IN_ATTESA);
    }

    @Test
    void propostaSenzaContattiPermetteModificaSoloIndirizzoOReferente() {
        Organization alpha = saveOptInNewTx("OPT Senza Contatti", "Via Vecchia 1", "Mario Rossi", null);
        asUser("opt.alpha", "OPERATORE_OPT", alpha.getId());

        UUID proposalId = proposalService.proposeUpdate("Via Vecchia 1", "Giulia Bianchi", "   ");

        asUser("banco.op", "OPERATORE_BANCO", null);
        proposalService.approve(proposalId);

        Organization reloaded = organizations.findById(alpha.getId()).orElseThrow();
        assertThat(reloaded.getAddress()).isEqualTo("Via Vecchia 1");
        assertThat(reloaded.getContactPerson()).isEqualTo("Giulia Bianchi");
        assertThat(reloaded.getContacts()).isNull();
    }

    @Test
    void approvazioneApplicaSoloCampiPropostiComeModificatiERegistraAuditDettagliato() {
        Organization alpha = saveOptInNewTx("OPT Selettiva", "Via Vecchia 1", "Mario Rossi", "081000000");
        asUser("opt.alpha", "OPERATORE_OPT", alpha.getId());

        UUID proposalId = proposalService.proposeUpdate("Via Nuova 99", "Mario Rossi", "081000000");

        newTx().executeWithoutResult(status -> {
            Organization current = organizations.findById(alpha.getId()).orElseThrow();
            current.update(
                    current.getName(),
                    current.getMunicipalityCode(),
                    current.getMunicipality(),
                    current.getAddress(),
                    current.getTaxCode(),
                    "Elena Neri",
                    "admin.op",
                    Instant.now());
            organizations.save(current);
        });

        asUser("banco.op", "OPERATORE_BANCO", null);
        proposalService.approve(proposalId);

        Organization reloaded = organizations.findById(alpha.getId()).orElseThrow();
        assertThat(reloaded.getAddress()).isEqualTo("Via Nuova 99");
        assertThat(reloaded.getContactPerson()).isEqualTo("Elena Neri");
        assertThat(reloaded.getContacts()).isEqualTo("081000000");

        List<AuditEventView> events = auditQueries.findBancoEvents(AuditEventType.OPT_MODIFICA_APPROVATA, null, null, 0)
                .getContent();
        assertThat(events)
                .filteredOn(e -> e.targetId().equals(alpha.getId().toString()))
                .singleElement()
                .satisfies(event -> {
                    assertThat(event.targetLabel()).contains("campi aggiornati: indirizzo");
                    assertThat(event.targetLabel()).contains(proposalId.toString());
                    assertThat(event.proposalId()).isEqualTo(proposalId.toString());
                    assertThat(event.targetLabel()).doesNotContain("referente");
                });
    }

    @Test
    void approvazioneConValoriAlLimite255CaratteriNonTroncaCampiERiferimentoProposta() {
        String oldAddress = "A".repeat(255);
        String oldContact = "B".repeat(255);
        String oldContacts = "C".repeat(255);
        String newAddress = "X".repeat(255);
        String newContact = "Y".repeat(255);
        String newContacts = "Z".repeat(255);

        Organization alpha = saveOptInNewTx("OPT Valori Lunghi " + "N".repeat(80), oldAddress, oldContact, oldContacts);
        asUser("opt.alpha", "OPERATORE_OPT", alpha.getId());
        UUID proposalId = proposalService.proposeUpdate(newAddress, newContact, newContacts);

        asUser("banco.op", "OPERATORE_BANCO", null);
        proposalService.approve(proposalId);

        List<AuditEventView> events = auditQueries.findBancoEvents(AuditEventType.OPT_MODIFICA_APPROVATA, null, null, 0)
                .getContent();
        assertThat(events)
                .filteredOn(e -> e.targetId().equals(alpha.getId().toString()))
                .singleElement()
                .satisfies(event -> {
                    assertThat(event.targetLabel().length()).isLessThanOrEqualTo(255);
                    assertThat(event.targetLabel()).contains("indirizzo, referente, contatti");
                    assertThat(event.targetLabel()).contains(proposalId.toString());
                });

        OrganizationChangeProposalView details = proposalService.proposalDetails(proposalId);
        assertThat(details.currentAddress()).isEqualTo(oldAddress);
        assertThat(details.proposedAddress()).isEqualTo(newAddress);
        assertThat(details.currentContactPerson()).isEqualTo(oldContact);
        assertThat(details.proposedContactPerson()).isEqualTo(newContact);
        assertThat(details.currentContacts()).isEqualTo(oldContacts);
        assertThat(details.proposedContacts()).isEqualTo(newContacts);
    }

    @Test
    void salvataggioDirettoDaFormObsoletoDopoApprovazioneSollevaConflitto() {
        Organization alpha = saveOptInNewTx("OPT Conflitto Admin", "Via Vecchia 1", "Mario Rossi", "081111");

        asUser("admin.op", "AMMINISTRATORE_ACCOUNT", null);
        OptDetails staleFormSnapshot = registryService.details(alpha.getId());

        asUser("opt.alpha", "OPERATORE_OPT", alpha.getId());
        UUID proposalId = proposalService.proposeUpdate("Via Approvata 2", "Mario Rossi", "081111");

        asUser("banco.op", "OPERATORE_BANCO", null);
        proposalService.approve(proposalId);

        asUser("admin.op", "AMMINISTRATORE_ACCOUNT", null);
        assertThatThrownBy(() -> registryService.update(
                alpha.getId(),
                staleFormSnapshot.version(),
                staleFormSnapshot.name(),
                staleFormSnapshot.municipalityCode(),
                "Via Vecchia 1",
                staleFormSnapshot.taxCode(),
                "Elena Neri",
                staleFormSnapshot.contacts(),
                staleFormSnapshot.category()))
                .isInstanceOf(OrganizationConflictException.class);

        Organization reloaded = organizations.findById(alpha.getId()).orElseThrow();
        assertThat(reloaded.getAddress()).isEqualTo("Via Approvata 2");
        assertThat(reloaded.getContactPerson()).isEqualTo("Mario Rossi");
    }

    @Test
    void approvazioneRilevaConflittoSeCampoPropostoModificatoNelFrattempo() {
        Organization alpha = saveOptInNewTx("OPT Conflitto Campo", "Via Vecchia 1", "Mario Rossi", null);
        asUser("opt.alpha", "OPERATORE_OPT", alpha.getId());

        UUID proposalId = proposalService.proposeUpdate("Via Proposta 10", "Mario Rossi", null);

        newTx().executeWithoutResult(status -> {
            Organization current = organizations.findById(alpha.getId()).orElseThrow();
            current.update(
                    current.getName(),
                    current.getMunicipalityCode(),
                    current.getMunicipality(),
                    "Via Admin 50",
                    current.getTaxCode(),
                    current.getContactPerson(),
                    "admin.op",
                    Instant.now());
            organizations.save(current);
        });

        asUser("banco.op", "OPERATORE_BANCO", null);
        assertThatThrownBy(() -> proposalService.approve(proposalId))
                .isInstanceOf(ProposalConflictException.class)
                .hasMessageContaining("indirizzo");

        Organization reloaded = organizations.findById(alpha.getId()).orElseThrow();
        assertThat(reloaded.getAddress()).isEqualTo("Via Admin 50");
        assertThat(proposals.findById(proposalId).orElseThrow().getStatus()).isEqualTo(ProposalStatus.IN_ATTESA);
    }

    @Test
    void propostaRifiutataConMotivoNonCambiaAnagraficaERegistraAuditAdmin() {
        Organization alpha = saveOptInNewTx("OPT Rifiuto", "Via Vecchia 1", "Mario Rossi", null);
        asUser("opt.alpha", "OPERATORE_OPT", alpha.getId());
        UUID proposalId = proposalService.proposeUpdate("Via Errata 0", "Giulia Bianchi", "0811234567");

        asUser("admin.op", "AMMINISTRATORE_ACCOUNT", null);
        proposalService.reject(proposalId, "Indirizzo civico inesistente");

        Organization reloaded = organizations.findById(alpha.getId()).orElseThrow();
        assertThat(reloaded.getAddress()).isEqualTo("Via Vecchia 1");
        assertThat(reloaded.getContactPerson()).isEqualTo("Mario Rossi");
        assertThat(reloaded.getContacts()).isNull();

        asUser("opt.alpha", "OPERATORE_OPT", alpha.getId());
        OptProfileView profile = proposalService.currentOptProfile();
        assertThat(profile.pendingProposal()).isEmpty();
        assertThat(profile.lastReviewedProposal())
                .isPresent()
                .get()
                .extracting(OrganizationChangeProposalView::status, OrganizationChangeProposalView::rejectionReason)
                .containsExactly(ProposalStatus.RIFIUTATA, "Indirizzo civico inesistente");

        asUser("admin.op", "AMMINISTRATORE_ACCOUNT", null);
        List<AuditEventView> adminEvents = auditQueries
                .findAdminEvents(AuditEventType.OPT_MODIFICA_RIFIUTATA_ADMIN, null, null, 0)
                .getContent();
        assertThat(adminEvents)
                .filteredOn(e -> e.targetId().equals(alpha.getId().toString()))
                .isNotEmpty();
    }

    @Test
    void optNonPuoProporreModificheAdAltraOpt() {
        Organization alpha = saveOptInNewTx("OPT Alpha", "Via Alpha", "Mario Rossi", null);
        Organization beta = saveOptInNewTx("OPT Beta", "Via Beta", "Luca Verdi", null);
        asUser("opt.alpha", "OPERATORE_OPT", alpha.getId());

        assertThatThrownBy(() ->
                proposalService.proposeUpdateFor(beta.getId(), "Via Hacker", "Altro", "000"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void revocaCompletataTraPrimaLetturaEAcquisizioneLockBloccaInvio() {
        Organization alpha = saveOptInNewTx("OPT Revoca Race", "Via Alpha", "Mario Rossi", null);
        UUID accountId = UUID.randomUUID();
        AtomicBoolean accountStillActive = new AtomicBoolean(true);

        setAuth("opt.revoked", "OPERATORE_OPT");
        when(actorContext.lockCurrentOptActorIfActive()).thenAnswer(invocation -> {
            // Simula il completamento della revoca dell'account subito prima dell'acquisizione del lock
            accountStillActive.set(false);
            return accountStillActive.get()
                    ? Optional.of(new LockedOptActor(accountId, alpha.getId()))
                    : Optional.empty();
        });

        assertThatThrownBy(() ->
                proposalService.proposeUpdate("Via Nuova", "Mario Rossi", null))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(proposals.findFirstByOrganizationIdAndStatusOrderByRequestedAtDesc(alpha.getId(), ProposalStatus.IN_ATTESA))
                .isEmpty();
    }

    @Test
    void decisioniOpposteConcorrentiInTransazioniSeparateGestisconoIlConflitto() throws Exception {
        Organization alpha = saveOptInNewTx("OPT Race Decision", "Via Iniziale 1", "Mario Rossi", null);
        asUser("opt.alpha", "OPERATORE_OPT", alpha.getId());
        UUID proposalId = proposalService.proposeUpdate("Via Concorrente 2", "Giulia Bianchi", "081999999");

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Throwable> errors = Collections.synchronizedList(new ArrayList<>());

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Callable<Void> approveTask = () -> {
                setAuth("banco.op", "OPERATORE_BANCO");
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                try {
                    proposalService.approve(proposalId);
                } catch (Throwable t) {
                    errors.add(t);
                } finally {
                    SecurityContextHolder.clearContext();
                }
                return null;
            };
            Callable<Void> rejectTask = () -> {
                setAuth("admin.op", "AMMINISTRATORE_ACCOUNT");
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                try {
                    proposalService.reject(proposalId, "Rifiuto concorrente");
                } catch (Throwable t) {
                    errors.add(t);
                } finally {
                    SecurityContextHolder.clearContext();
                }
                return null;
            };

            Future<Void> f1 = pool.submit(approveTask);
            Future<Void> f2 = pool.submit(rejectTask);
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            f1.get(10, TimeUnit.SECONDS);
            f2.get(10, TimeUnit.SECONDS);
        }

        assertThat(errors).singleElement().isInstanceOf(ProposalConflictException.class);

        OrganizationChangeProposal finalProposal = proposals.findById(proposalId).orElseThrow();
        Organization finalOrg = organizations.findById(alpha.getId()).orElseThrow();
        setAuth("banco.op", "OPERATORE_BANCO");
        long approvedAuditCount = auditQueries.findBancoEvents(AuditEventType.OPT_MODIFICA_APPROVATA, null, null, 0)
                .getContent().stream().filter(e -> e.targetId().equals(alpha.getId().toString())).count();
        setAuth("admin.op", "AMMINISTRATORE_ACCOUNT");
        long rejectedAuditCount = auditQueries.findAdminEvents(AuditEventType.OPT_MODIFICA_RIFIUTATA_ADMIN, null, null, 0)
                .getContent().stream().filter(e -> e.targetId().equals(alpha.getId().toString())).count();

        if (finalProposal.getStatus() == ProposalStatus.APPROVATA) {
            assertThat(finalOrg.getAddress()).isEqualTo("Via Concorrente 2");
            assertThat(approvedAuditCount).isEqualTo(1);
            assertThat(rejectedAuditCount).isZero();
        } else {
            assertThat(finalProposal.getStatus()).isEqualTo(ProposalStatus.RIFIUTATA);
            assertThat(finalOrg.getAddress()).isEqualTo("Via Iniziale 1");
            assertThat(approvedAuditCount).isZero();
            assertThat(rejectedAuditCount).isEqualTo(1);
        }
    }

    @Test
    void dueInviiConcorrentiCreanoUnaSolaPropostaInAttesa() throws Exception {
        Organization alpha = saveOptInNewTx("OPT Double Submit", "Via Base 1", "Mario Rossi", null);
        UUID sharedAccountId = UUID.randomUUID();
        when(actorContext.lockCurrentOptActorIfActive())
                .thenReturn(Optional.of(new LockedOptActor(sharedAccountId, alpha.getId())));

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        List<UUID> createdIds = Collections.synchronizedList(new ArrayList<>());
        List<Throwable> errors = Collections.synchronizedList(new ArrayList<>());

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Callable<Void> submit1 = () -> {
                setAuth("opt.alpha", "OPERATORE_OPT");
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                try {
                    createdIds.add(proposalService.proposeUpdate("Via Prima 1", "Referente 1", null));
                } catch (Throwable t) {
                    errors.add(t);
                } finally {
                    SecurityContextHolder.clearContext();
                }
                return null;
            };
            Callable<Void> submit2 = () -> {
                setAuth("opt.alpha", "OPERATORE_OPT");
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                try {
                    createdIds.add(proposalService.proposeUpdate("Via Seconda 2", "Referente 2", null));
                } catch (Throwable t) {
                    errors.add(t);
                } finally {
                    SecurityContextHolder.clearContext();
                }
                return null;
            };

            Future<Void> f1 = pool.submit(submit1);
            Future<Void> f2 = pool.submit(submit2);
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            f1.get(10, TimeUnit.SECONDS);
            f2.get(10, TimeUnit.SECONDS);
        }

        assertThat(createdIds).hasSize(1);
        assertThat(errors).singleElement().isInstanceOf(IllegalArgumentException.class);
        assertThat(proposals.findFirstByOrganizationIdAndStatusOrderByRequestedAtDesc(alpha.getId(), ProposalStatus.IN_ATTESA))
                .isPresent();
    }

    @Test
    void privacyParticipantEsportaEAnonimizzaStoricoProposte() {
        Organization alpha = saveOptInNewTx("OPT Privacy", "Via Vecchia 1", "Mario Rossi", null);
        UUID accountId = UUID.randomUUID();
        asUser("opt.privacy", "OPERATORE_OPT", alpha.getId(), accountId);
        UUID proposalId = proposalService.proposeUpdate("Via Privacy 2", "Mario Rossi", "081777777");

        asUser("admin.op", "AMMINISTRATORE_ACCOUNT", null);
        proposalService.reject(proposalId, "Verifica GDPR");

        AccountDataSection exported = privacyParticipants.stream()
                .map(p -> p.exportAccountData(accountId, alpha.getId()))
                .filter(s -> "organization_change_proposals".equals(s.section()))
                .findFirst()
                .orElseThrow();
        assertThat(exported.entries()).hasSize(1);
        assertThat(exported.entries().getFirst().fields())
                .anyMatch(f -> f.key().equals("requestedBy") && f.value().equals("opt.privacy"))
                .anyMatch(f -> f.key().equals("status") && f.value().equals("RIFIUTATA"));

        privacyParticipants.forEach(p -> p.anonymizeAccountData(accountId));

        OrganizationChangeProposal anonymized = proposals.findById(proposalId).orElseThrow();
        assertThat(anonymized.getRequestedBy()).isEqualTo("account-anonimizzato");
        assertThat(anonymized.getStatus()).isEqualTo(ProposalStatus.RIFIUTATA);
        assertThat(anonymized.getRejectionReason()).isEqualTo("Verifica GDPR");
        assertThat(anonymized.getReviewedAt()).isNotNull();
    }
}