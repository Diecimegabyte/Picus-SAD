package picus.organizations.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.UserRole;
import picus.identity.application.AccountPrivacyService;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;
import picus.organizations.application.OptChangeProposalService;
import picus.organizations.application.OptDetails;
import picus.organizations.application.OptRegistryService;
import picus.organizations.domain.OrganizationChangeProposal;
import picus.organizations.domain.OrganizationChangeProposalRepository;
import picus.organizations.domain.ProposalStatus;

/**
 * Verifica end-to-end dei percorsi HTTP di US-34 (#196) con MockMvc, Spring Security e H2 reali:
 * proposta OPT, approvazione/rifiuto Banco e Admin, conflitto su form obsoleto o privo di versione,
 * registro audit con link al dettaglio storico, matrice ruoli e anonimizzazione GDPR (#175).
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:opt-proposal-flow")
@AutoConfigureMockMvc
@Transactional
class OptChangeProposalFlowTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserAccountRepository userAccounts;

    @Autowired
    private OrganizationChangeProposalRepository proposals;

    @Autowired
    private OptChangeProposalService proposalService;

    @Autowired
    private OptRegistryService optRegistry;

    @Autowired
    private AccountPrivacyService privacyService;

    private static RequestPostProcessor optAlpha() {
        return user("operatore-opt").roles("OPERATORE_OPT");
    }

    private static RequestPostProcessor optBeta() {
        return user("operatore-opt-2").roles("OPERATORE_OPT");
    }

    private static RequestPostProcessor banco() {
        return user("operatore-banco").roles("OPERATORE_BANCO");
    }

    private static RequestPostProcessor admin() {
        return user("amministratore-account").roles("AMMINISTRATORE_ACCOUNT");
    }

    @Test
    void optSubmitsProposalAndBancoApprovesViaHttpWithAuditTrailAndHistoricalLink() throws Exception {
        UserAccount optAccount = userAccounts.findByUsernameOrEmail("operatore-opt").orElseThrow();

        mvc.perform(get("/opt/profile").with(optAlpha()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La mia anagrafica")))
                .andExpect(content().string(containsString("Dati istituzionali")));

        // Senza CSRF viene respinto
        mvc.perform(post("/opt/profile")
                        .param("address", "Via Nuova HTTP 42")
                        .param("contactPerson", "Giulia Bianchi")
                        .param("contacts", "")
                        .with(optAlpha()))
                .andExpect(status().isForbidden());

        // Con CSRF crea la proposta
        mvc.perform(post("/opt/profile")
                        .param("address", "Via Nuova HTTP 42")
                        .param("contactPerson", "Giulia Bianchi")
                        .param("contacts", "")
                        .with(csrf())
                        .with(optAlpha()))
                .andExpect(redirectedUrl("/opt/profile?proposed"));

        OrganizationChangeProposal pending = proposals
                .findFirstByOrganizationIdAndStatusOrderByRequestedAtDesc(optAccount.getOrganizationId(), ProposalStatus.IN_ATTESA)
                .orElseThrow();

        // L'OPT vede la proposta in attesa e i dati ufficiali ancora invariati
        mvc.perform(get("/opt/profile").with(optAlpha()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Modifica in attesa di approvazione")))
                .andExpect(content().string(containsString("Via Nuova HTTP 42")));

        // Il Banco vede l'elenco, il dettaglio prima/dopo e approva
        mvc.perform(get("/banco/organizations/proposals").with(banco()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("operatore-opt")));

        mvc.perform(get("/banco/organizations/proposals/{id}", pending.getId()).with(banco()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Via Nuova HTTP 42")))
                .andExpect(content().string(containsString("Giulia Bianchi")));

        // Un basePath passato nella richiesta non deve guidare il redirect (open redirect, SonarCloud S5146)
        mvc.perform(post("/banco/organizations/proposals/{id}/approve", pending.getId())
                        .param("basePath", "https://evil.example")
                        .with(csrf())
                        .with(banco()))
                .andExpect(redirectedUrl("/banco/organizations/proposals?approved"));

        // L'OPT vede l'anagrafica aggiornata e lo stato Approvata
        mvc.perform(get("/opt/profile").with(optAlpha()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Via Nuova HTTP 42")))
                .andExpect(content().string(containsString("Approvata")));

        // Il registro attività del Banco riporta la modifica approvata e il link diretto al dettaglio storico
        String expectedDetailUrl = "/banco/organizations/proposals/" + pending.getId();
        mvc.perform(get("/banco/activity").with(banco()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(expectedDetailUrl)));

        mvc.perform(get(expectedDetailUrl).with(banco()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Via Nuova HTTP 42")))
                .andExpect(content().string(containsString("Giulia Bianchi")));
    }

    @Test
    void adminDirectSaveWithoutVersionIsRejectedAndLeavesOrganizationUnchanged() throws Exception {
        UserAccount optAccount = userAccounts.findByUsernameOrEmail("operatore-opt").orElseThrow();
        UUID orgId = optAccount.getOrganizationId();

        OptDetails current;
        try {
            authenticateAdmin();
            current = optRegistry.details(orgId);
        } finally {
            SecurityContextHolder.clearContext();
        }

        // POST senza campo version: respinto, ricarica il modulo senza alterare l'anagrafica
        mvc.perform(post("/admin/organizations/{id}", orgId)
                        .param("name", current.name())
                        .param("municipalityCode", current.municipalityCode())
                        .param("address", "Via Senza Versione 99")
                        .param("taxCode", current.taxCode())
                        .param("contactPerson", "Referente Non Salvato")
                        .with(csrf())
                        .with(admin()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Versione del modulo mancante: ricarica il modulo e riprova.")))
                .andExpect(content().string(containsString(current.address())));
        OptDetails after;
        try {
            authenticateAdmin();
            after = optRegistry.details(orgId);
        } finally {
            SecurityContextHolder.clearContext();
        }
        assertThat(after.address()).isEqualTo(current.address());
        assertThat(after.contactPerson()).isEqualTo(current.contactPerson());
    }

    @Test
    void adminDirectSaveWithStaleVersionAfterProposalApprovalShowsConflict() throws Exception {
        UserAccount optAccount = userAccounts.findByUsernameOrEmail("operatore-opt").orElseThrow();
        UUID orgId = optAccount.getOrganizationId();

        mvc.perform(get("/admin/organizations/{id}/edit", orgId).with(admin()))
                .andExpect(status().isOk());

        OptDetails initialDetails;
        try {
            authenticateAdmin();
            initialDetails = optRegistry.details(orgId);
        } finally {
            SecurityContextHolder.clearContext();
        }

        mvc.perform(post("/opt/profile")
                        .param("address", "Via Approvata Dal Banco 77")
                        .param("contactPerson", initialDetails.contactPerson())
                        .param("contacts", "")
                        .with(csrf())
                        .with(optAlpha()))
                .andExpect(redirectedUrl("/opt/profile?proposed"));

        OrganizationChangeProposal pending = proposals
                .findFirstByOrganizationIdAndStatusOrderByRequestedAtDesc(orgId, ProposalStatus.IN_ATTESA)
                .orElseThrow();

        mvc.perform(post("/banco/organizations/proposals/{id}/approve", pending.getId())
                        .with(csrf())
                        .with(banco()))
                .andExpect(redirectedUrl("/banco/organizations/proposals?approved"));

        mvc.perform(post("/admin/organizations/{id}", orgId)
                        .param("version", String.valueOf(initialDetails.version()))
                        .param("name", initialDetails.name())
                        .param("municipalityCode", initialDetails.municipalityCode())
                        .param("address", initialDetails.address())
                        .param("taxCode", initialDetails.taxCode())
                        .param("contactPerson", "Referente Sovrascritto")
                        .with(csrf())
                        .with(admin()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("aggiornata nel frattempo")))
                .andExpect(content().string(containsString("Via Approvata Dal Banco 77")));
    }

    @Test
    void adminRejectsProposalWithReasonAndOptSeesRejectionReasonAndHistoricalLink() throws Exception {
        UserAccount optAccount = userAccounts.findByUsernameOrEmail("operatore-opt-2").orElseThrow();

        mvc.perform(post("/opt/profile")
                        .param("address", "Via Errata 999")
                        .param("contactPerson", "Referente Beta")
                        .param("contacts", "081555444")
                        .with(csrf())
                        .with(optBeta()))
                .andExpect(redirectedUrl("/opt/profile?proposed"));

        OrganizationChangeProposal pending = proposals
                .findFirstByOrganizationIdAndStatusOrderByRequestedAtDesc(optAccount.getOrganizationId(), ProposalStatus.IN_ATTESA)
                .orElseThrow();

        mvc.perform(post("/admin/organizations/proposals/{id}/reject", pending.getId())
                        .param("reason", "   ")
                        .with(csrf())
                        .with(admin()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Inserisci il motivo del rifiuto")));

        mvc.perform(post("/admin/organizations/proposals/{id}/reject", pending.getId())
                        .param("reason", "Civico non verificabile")
                        .with(csrf())
                        .with(admin()))
                .andExpect(redirectedUrl("/admin/organizations/proposals?rejected"));

        mvc.perform(get("/opt/profile").with(optBeta()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rifiutata")))
                .andExpect(content().string(containsString("Civico non verificabile")));

        // Il registro attività dell'Amministratore riporta il rifiuto e il link al dettaglio storico
        String expectedDetailUrl = "/admin/organizations/proposals/" + pending.getId();
        mvc.perform(get("/admin/activity").with(admin()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("modifica rifiutata")))
                .andExpect(content().string(containsString(expectedDetailUrl)));

        mvc.perform(get(expectedDetailUrl).with(admin()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Via Errata 999")))
                .andExpect(content().string(containsString("Referente Beta")));
    }

    @Test
    void gdprExportAndAnonymizationIncludeAndMaskProposalRequester() throws Exception {
        mvc.perform(post("/admin/accounts/opt")
                        .param("username", "opt-gdpr-test")
                        .param("email", "opt-gdpr@example.org")
                        .param("initialPassword", "password-lunga-sicura")
                        .param("confirmPassword", "password-lunga-sicura")
                        .param("name", "OPT GDPR Test")
                        .param("municipalityCode", "063049")
                        .param("address", "Via GDPR 1")
                        .param("taxCode", "CFGDPR01")
                        .param("contactPerson", "Anna Verdi")
                        .with(csrf())
                        .with(admin()))
                .andExpect(redirectedUrl("/admin"));

        UserAccount gdprAccount = userAccounts.findByUsernameOrEmail("opt-gdpr-test").orElseThrow();

        mvc.perform(post("/opt/profile")
                        .param("address", "Via GDPR 2")
                        .param("contactPerson", "Anna Verdi")
                        .param("contacts", "gdpr@example.org")
                        .with(csrf())
                        .with(user("opt-gdpr-test").roles("OPERATORE_OPT")))
                .andExpect(redirectedUrl("/opt/profile?proposed"));

        OrganizationChangeProposal proposal = proposals
                .findFirstByOrganizationIdAndStatusOrderByRequestedAtDesc(gdprAccount.getOrganizationId(), ProposalStatus.IN_ATTESA)
                .orElseThrow();

        mvc.perform(post("/admin/organizations/proposals/{id}/reject", proposal.getId())
                        .param("reason", "Rifiuto prima di anonimizzazione")
                        .with(csrf())
                        .with(admin()))
                .andExpect(redirectedUrl("/admin/organizations/proposals?rejected"));

        String jsonExport;
        try {
            authenticateAdmin();
            jsonExport = new String(privacyService.exportAsJson(gdprAccount.getId()), StandardCharsets.UTF_8);
        } finally {
            SecurityContextHolder.clearContext();
        }
        assertThat(jsonExport)
                .contains("organization_change_proposals")
                .contains("opt-gdpr-test")
                .contains("Via GDPR 2");

        mvc.perform(post("/admin/accounts/{id}/revoke", gdprAccount.getId())
                        .with(csrf())
                        .with(admin()))
                .andExpect(redirectedUrl("/admin"));

        try {
            authenticateAdmin();
            privacyService.anonymizeAccount(gdprAccount.getId());
        } finally {
            SecurityContextHolder.clearContext();
        }

        mvc.perform(get("/admin/organizations/proposals/{id}", proposal.getId()).with(admin()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("account-anonimizzato")))
                .andExpect(content().string(containsString("Via GDPR 2")));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentProposalSubmissionAndAccountRevocationAnonymizationAreSerialized() throws Exception {
        String username = "opt-race-" + UUID.randomUUID().toString().substring(0, 8);
        mvc.perform(post("/admin/accounts/opt")
                        .param("username", username)
                        .param("email", username + "@example.org")
                        .param("initialPassword", "password-lunga-sicura")
                        .param("confirmPassword", "password-lunga-sicura")
                        .param("name", "OPT Race Revoke " + username)
                        .param("municipalityCode", "063049")
                        .param("address", "Via Race 1")
                        .param("taxCode", "CFRACE01")
                        .param("contactPerson", "Marco Neri")
                        .with(csrf())
                        .with(admin()))
                .andExpect(redirectedUrl("/admin"));

        UserAccount raceAccount = userAccounts.findByUsernameOrEmail(username).orElseThrow();
        UUID orgId = raceAccount.getOrganizationId();

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        List<UUID> createdProposals = Collections.synchronizedList(new ArrayList<>());
        List<Throwable> submissionErrors = Collections.synchronizedList(new ArrayList<>());

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Callable<Void> submitTask = () -> {
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(
                                username,
                                "password",
                                List.of(new SimpleGrantedAuthority("ROLE_OPERATORE_OPT"))));
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                try {
                    createdProposals.add(proposalService.proposeUpdate("Via Race 2", "Marco Neri", "081333444"));
                } catch (Throwable t) {
                    submissionErrors.add(t);
                } finally {
                    SecurityContextHolder.clearContext();
                }
                return null;
            };
            Callable<Void> revokeAndAnonymizeTask = () -> {
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                mvc.perform(post("/admin/accounts/{id}/revoke", raceAccount.getId())
                                .with(csrf())
                                .with(admin()))
                        .andExpect(redirectedUrl("/admin"));
                try {
                    authenticateAdmin();
                    privacyService.anonymizeAccount(raceAccount.getId());
                } finally {
                    SecurityContextHolder.clearContext();
                }
                return null;
            };

            Future<Void> f1 = pool.submit(submitTask);
            Future<Void> f2 = pool.submit(revokeAndAnonymizeTask);
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            f1.get(10, TimeUnit.SECONDS);
            f2.get(10, TimeUnit.SECONDS);
        }

        if (createdProposals.isEmpty()) {
            assertThat(submissionErrors).singleElement().isInstanceOf(AccessDeniedException.class);
        } else {
            assertThat(createdProposals).hasSize(1);
            OrganizationChangeProposal saved = proposals.findById(createdProposals.getFirst()).orElseThrow();
            assertThat(saved.getOrganizationId()).isEqualTo(orgId);
            assertThat(saved.getRequestedBy()).isEqualTo("account-anonimizzato");
        }
    }

    @Test
    void anonymousUsersRedirectToLogin() throws Exception {
        UUID randomId = UUID.randomUUID();
        mvc.perform(get("/opt/profile")).andExpect(redirectedUrl("http://localhost/login"));
        mvc.perform(get("/banco/organizations/proposals")).andExpect(redirectedUrl("http://localhost/login"));
        mvc.perform(get("/admin/organizations/proposals/" + randomId)).andExpect(redirectedUrl("http://localhost/login"));
    }

    @ParameterizedTest(name = "{0} riceve 403 sulle aree non autorizzate")
    @EnumSource(UserRole.class)
    void roleAccessMatrixIsEnforced(UserRole role) throws Exception {
        RequestPostProcessor actor = user("utente-matrice").roles(role.name());
        UUID randomId = UUID.randomUUID();

        if (role != UserRole.OPERATORE_OPT) {
            mvc.perform(get("/opt/profile").with(actor)).andExpect(status().isForbidden());
            mvc.perform(post("/opt/profile")
                            .param("address", "Via X")
                            .param("contactPerson", "Ref X")
                            .with(csrf())
                            .with(actor))
                    .andExpect(status().isForbidden());
        }
        if (role != UserRole.OPERATORE_BANCO) {
            mvc.perform(get("/banco/organizations/proposals").with(actor)).andExpect(status().isForbidden());
            mvc.perform(post("/banco/organizations/proposals/{id}/approve", randomId).with(csrf()).with(actor))
                    .andExpect(status().isForbidden());
        }
        if (role != UserRole.AMMINISTRATORE_ACCOUNT) {
            mvc.perform(get("/admin/organizations/proposals").with(actor)).andExpect(status().isForbidden());
            mvc.perform(post("/admin/organizations/proposals/{id}/reject", randomId)
                            .param("reason", "Motivo")
                            .with(csrf())
                            .with(actor))
                    .andExpect(status().isForbidden());
        }
    }

    private static void authenticateAdmin() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "amministratore-account",
                        "password",
                        List.of(new SimpleGrantedAuthority("ROLE_AMMINISTRATORE_ACCOUNT"))));
    }
}