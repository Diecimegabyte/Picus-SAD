package picus.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import picus.audit.api.AuditEventRecorder;
import picus.audit.api.AuditEventType;
import picus.audit.api.AuditRetentionService;
import picus.audit.api.AuditTargetType;
import picus.audit.application.AuditQueryService;
import picus.audit.domain.AuditEventKind;
import picus.audit.domain.AuditTargetKind;
import picus.identity.application.AccountAdministrationService;
import picus.identity.application.NewOptAccount;
import picus.organizations.application.OptRegistryService;
import picus.requests.application.RequestService;
import picus.requests.domain.RecipientType;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuditActivityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuditEventRecorder recorder;

    @Autowired
    private AuditQueryService auditQueries;

    @Autowired
    private AuditRetentionService retentionService;

    @Autowired
    private OptRegistryService optRegistry;

    @Autowired
    private AccountAdministrationService accountAdmin;

    @Autowired
    private RequestService requestService;

    @Autowired
    private ServiceRequestRepository requestRepository;

    @Test
    void enumApiEDominioRestanoAllineati() {
        assertThat(Arrays.stream(AuditEventType.values()).map(Enum::name))
                .containsExactlyInAnyOrderElementsOf(
                        Arrays.stream(AuditEventKind.values()).map(Enum::name).toList());
        for (AuditEventType type : AuditEventType.values()) {
            AuditEventKind kind = AuditEventKind.valueOf(type.name());
            assertThat(kind.getScope().name()).isEqualTo(type.getScope().name());
        }
        assertThat(Arrays.stream(AuditTargetType.values()).map(Enum::name))
                .containsExactlyInAnyOrderElementsOf(
                        Arrays.stream(AuditTargetKind.values()).map(Enum::name).toList());
    }

    @Test
    @WithMockUser(username = "operatore-banco", roles = "OPERATORE_BANCO")
    void operazioneSuPraticaProduceEventoVisibileSoloAlBanco() throws Exception {
        Instant now = Instant.now();
        String today = now.atZone(ZoneId.of("Europe/Rome")).toLocalDate().toString();
        UUID requestId = UUID.randomUUID();
        recorder.recordAt(AuditEventType.RICHIESTA_PRESA_IN_CARICO, "operatore-banco", now,
                AuditTargetType.PRATICA, requestId.toString(), "Richiesta 00999");
        recorder.recordAt(AuditEventType.ACCOUNT_REVOCATO, "amministratore-account", now,
                AuditTargetType.ACCOUNT, UUID.randomUUID().toString(), "opt-revocata");

        mockMvc.perform(get("/banco/activity")
                        .param("tipo", "RICHIESTA_PRESA_IN_CARICO")
                        .param("dal", today)
                        .param("al", today))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Presa in carico pratica")))
                .andExpect(content().string(containsString("Richiesta 00999")))
                .andExpect(content().string(containsString("operatore-banco")))
                .andExpect(content().string(not(containsString("opt-revocata"))));
    }

    @Test
    @WithMockUser(username = "amministratore-account", roles = "AMMINISTRATORE_ACCOUNT")
    void amministratoreVedeSoloEventiAccountEOpt() throws Exception {
        recorder.record(AuditEventType.OPT_REGISTRATA, "amministratore-account",
                AuditTargetType.OPT, UUID.randomUUID().toString(), "Associazione Sole");
        recorder.record(AuditEventType.RICHIESTA_ACCETTATA, "operatore-banco",
                AuditTargetType.PRATICA, UUID.randomUUID().toString(), "Richiesta 00888");

        mockMvc.perform(get("/admin/activity"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Registrazione OPT")))
                .andExpect(content().string(containsString("Associazione Sole")))
                .andExpect(content().string(not(containsString("Richiesta 00888"))));
    }

    @Test
    @WithMockUser(username = "amministratore-account", roles = "AMMINISTRATORE_ACCOUNT")
    void registrazioneEModificaOptProduconoEventiAuditEndToEnd() throws Exception {
        UUID optId = optRegistry.registerOpt(
                "Cooperativa Nuova Luce", "063049", "Via Toledo 10", "CF9988776655", "Giulia Conti");
        optRegistry.update(
                optId, "Cooperativa Nuova Luce ETS", "063049", "Via Toledo 12", "CF9988776655", "Giulia Conti", "Altro");

        mockMvc.perform(get("/admin/activity"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Registrazione OPT")))
                .andExpect(content().string(containsString("Cooperativa Nuova Luce")))
                .andExpect(content().string(containsString("Modifica anagrafica OPT")))
                .andExpect(content().string(containsString("Cooperativa Nuova Luce ETS")));
    }

    @Test
    @WithMockUser(username = "amministratore-account", roles = "AMMINISTRATORE_ACCOUNT")
    void salvataggioAccountSenzaModificheNonGeneraEventoAudit() {
        UUID accountId = accountAdmin.createOptAccount(new NewOptAccount(
                "opt-noop", "opt-noop@example.test", "PasswordSicura1!",
                "Associazione Noop", "063049", "Via Roma 1", "CF4455667788", "Anna Rossi"));

        accountAdmin.updateOptAccount(accountId, "opt-noop@example.test");

        var events = auditQueries.findAdminEvents(AuditEventType.ACCOUNT_MODIFICATO, null, null, 0);
        assertThat(events.getContent())
                .noneMatch(e -> e.targetId().equals(accountId.toString()));
    }

    @Test
    @WithMockUser(username = "operatore-banco", roles = "OPERATORE_BANCO")
    void rifiutoPraticaDaBancoProduceEventoAuditEndToEndSenzaMotivazioneSensibile() throws Exception {
        ServiceRequest saved = requestRepository.save(new ServiceRequest(
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                UUID.randomUUID(),
                RecipientType.SINGOLO,
                "Nota riservata assistito"));
        saved.takeCharge();
        requestRepository.save(saved);

        requestService.rejectRequest(saved.getId(), "Motivazione riservata da non esporre");

        mockMvc.perform(get("/banco/activity").param("tipo", "RICHIESTA_RIFIUTATA"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rifiuto definitivo pratica")))
                .andExpect(content().string(containsString("operatore-banco")))
                .andExpect(content().string(not(containsString("Motivazione riservata da non esporre"))))
                .andExpect(content().string(not(containsString("Nota riservata assistito"))));
    }

    @Test
    @WithMockUser(username = "operatore-opt", roles = "OPERATORE_OPT")
    void ruoloSenzaPermessoNonAccedeAllePagineDiAudit() throws Exception {
        mockMvc.perform(get("/banco/activity")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/activity")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "operatore-banco", roles = "OPERATORE_BANCO")
    void bancoNonAccedeAllaPaginaAdminEViceversa() throws Exception {
        mockMvc.perform(get("/admin/activity")).andExpect(status().isForbidden());
        mockMvc.perform(post("/banco/activity").with(csrf())).andExpect(status().isMethodNotAllowed());
        mockMvc.perform(delete("/banco/activity/" + UUID.randomUUID()).with(csrf())).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "operatore-banco", roles = "OPERATORE_BANCO")
    void parametriMalformatiNeiFiltriMostranoMessaggioMantenendoIlMenu() throws Exception {
        mockMvc.perform(get("/banco/activity").param("dal", "2026-13-01"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Parametro di filtro non valido")))
                .andExpect(content().string(containsString("/logout")));

        mockMvc.perform(get("/banco/activity").param("tipo", "EVENTO_INESISTENTE"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Parametro di filtro non valido")))
                .andExpect(content().string(containsString("/logout")));

        mockMvc.perform(get("/banco/activity").param("page", "abc"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Parametro di filtro non valido")))
                .andExpect(content().string(containsString("/logout")));
    }

    @Test
    @WithMockUser(username = "operatore-banco", roles = "OPERATORE_BANCO")
    void dateFuoriIntervalloApplicativoMostranoErroreMantenendoIlMenu() throws Exception {
        mockMvc.perform(get("/banco/activity").param("al", LocalDate.MAX.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La data deve essere compresa tra il 1970 e il 2999")))
                .andExpect(content().string(containsString("/logout")));

        mockMvc.perform(get("/banco/activity").param("dal", LocalDate.MIN.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La data deve essere compresa tra il 1970 e il 2999")))
                .andExpect(content().string(containsString("/logout")));
    }

    @Test
    @WithMockUser(username = "nopassword_admin", roles = "AMMINISTRATORE_ACCOUNT")
    void mascheraTokenOLinkDiResetSenzaAnnullareOperazioneEAccettaUsernameConPassword() throws Exception {
        UUID optId = optRegistry.registerOpt(
                "Coop token=segreto123", "063049", "Via Roma 5", "CF1122334455", "Marco Neri");
        recorder.recordAt(
                AuditEventType.ACCOUNT_MODIFICATO,
                "nopassword_admin",
                Instant.now(),
                AuditTargetType.ACCOUNT,
                UUID.randomUUID().toString(),
                "https://picus.example/password-reset?token=segreto");

        assertThat(optRegistry.details(optId).name()).isEqualTo("Coop token=segreto123");

        mockMvc.perform(get("/admin/activity"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("nopassword_admin")))
                .andExpect(content().string(containsString("Coop token=***")))
                .andExpect(content().string(containsString("[redacted]")))
                .andExpect(content().string(not(containsString("segreto123"))))
                .andExpect(content().string(not(containsString("token=segreto"))));
    }

    @Test
    @WithMockUser(username = "amministratore-account", roles = "AMMINISTRATORE_ACCOUNT")
    void conservaRagioneSocialeFinoA255CaratteriETroncaOltreSenzaSpezzareEmoji() {
        String name240 = "A".repeat(240);
        UUID optId = optRegistry.registerOpt(name240, "063049", "Via Roma 5", "CF2233445566", "Marco Neri");

        var registeredEvents = auditQueries.findAdminEvents(AuditEventType.OPT_REGISTRATA, null, null, 0);
        assertThat(registeredEvents.getContent())
                .anySatisfy(e -> {
                    assertThat(e.targetId()).isEqualTo(optId.toString());
                    assertThat(e.targetLabel()).isEqualTo(name240);
                });

        // Emoji (coppia surrogate UTF-16) esattamente a cavallo dell'indice 253..254
        String overLimitWithEmoji = "B".repeat(253) + "🌱" + "C".repeat(20);
        recorder.record(AuditEventType.OPT_MODIFICATA, "amministratore-account",
                AuditTargetType.OPT, UUID.randomUUID().toString(), overLimitWithEmoji);

        var modifiedEvents = auditQueries.findAdminEvents(AuditEventType.OPT_MODIFICATA, null, null, 0);
        assertThat(modifiedEvents.getContent())
                .anySatisfy(e -> {
                    assertThat(e.targetLabel()).hasSize(254);
                    assertThat(e.targetLabel()).endsWith("…");
                    assertThat(e.targetLabel().chars().anyMatch(ch -> Character.isSurrogate((char) ch))).isFalse();
                });
    }

    @Test
    @WithMockUser(username = "amministratore-account", roles = "AMMINISTRATORE_ACCOUNT")
    void paginaOltreLaFineOEnormeRiportaAllUltimaPaginaValida() throws Exception {
        recorder.record(AuditEventType.OPT_REGISTRATA, "admin",
                AuditTargetType.OPT, UUID.randomUUID().toString(), "OPT Unica");

        mockMvc.perform(get("/admin/activity").param("page", "999"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pagina 1 di 1")))
                .andExpect(content().string(containsString("OPT Unica")));

        mockMvc.perform(get("/admin/activity").param("page", "107374183"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pagina 1 di 1")))
                .andExpect(content().string(containsString("OPT Unica")))
                .andExpect(content().string(containsString("/logout")));
    }

    @Test
    @WithMockUser(username = "amministratore-account", roles = "AMMINISTRATORE_ACCOUNT")
    void purgeOlderThanEliminaSoloEventiOltreLaSoglia() {
        Instant now = Instant.now();
        recorder.recordAt(AuditEventType.OPT_REGISTRATA, "admin", now.minus(400, ChronoUnit.DAYS),
                AuditTargetType.OPT, UUID.randomUUID().toString(), "Vecchia OPT");
        recorder.recordAt(AuditEventType.OPT_REGISTRATA, "admin", now.minus(5, ChronoUnit.DAYS),
                AuditTargetType.OPT, UUID.randomUUID().toString(), "Recente OPT");

        long deleted = retentionService.purgeOlderThan(now.minus(365, ChronoUnit.DAYS));

        assertThat(deleted).isGreaterThanOrEqualTo(1L);
        var remaining = auditQueries.findAdminEvents(AuditEventType.OPT_REGISTRATA, null, null, 0);
        assertThat(remaining.getContent()).extracting(e -> e.targetLabel())
                .contains("Recente OPT")
                .doesNotContain("Vecchia OPT");
    }

    @Test
    @WithMockUser(username = "amministratore-account", roles = "AMMINISTRATORE_ACCOUNT")
    void linkStoricoPropostaUsaSoloRiferimentoStrutturatoSuEventiDiDecisioneUs34() throws Exception {
        UUID fakeProposalIdInName = UUID.randomUUID();
        UUID realProposalId = UUID.randomUUID();

        // Evento preesistente (non decisione US-34) con testo simile a un riferimento nella ragione sociale
        recorder.record(
                AuditEventType.OPT_REGISTRATA,
                "amministratore-account",
                AuditTargetType.OPT,
                UUID.randomUUID().toString(),
                "Coop (proposta " + fakeProposalIdInName + ")");

        // Evento decisione US-34 con ragione sociale ambigua e riferimento strutturato distinto
        recorder.record(
                AuditEventType.OPT_MODIFICA_APPROVATA_ADMIN,
                "amministratore-account",
                AuditTargetType.OPT,
                UUID.randomUUID().toString(),
                "Coop (proposta " + fakeProposalIdInName + ") — campi aggiornati: indirizzo",
                realProposalId.toString());

        var registered = auditQueries.findAdminEvents(AuditEventType.OPT_REGISTRATA, null, null, 0).getContent();
        assertThat(registered).allSatisfy(event -> assertThat(event.proposalId()).isNull());

        mockMvc.perform(get("/admin/activity"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/admin/organizations/proposals/" + realProposalId)))
                .andExpect(content().string(not(containsString("/admin/organizations/proposals/" + fakeProposalIdInName))));
    }
}
