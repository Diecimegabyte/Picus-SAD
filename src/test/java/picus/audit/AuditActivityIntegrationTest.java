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
        UUID requestId = UUID.randomUUID();
        recorder.record(AuditEventType.RICHIESTA_PRESA_IN_CARICO, "operatore-banco",
                AuditTargetType.PRATICA, requestId.toString(), "R-00999");
        recorder.record(AuditEventType.ACCOUNT_REVOCATO, "amministratore-account",
                AuditTargetType.ACCOUNT, UUID.randomUUID().toString(), "opt-revocata");

        String today = LocalDate.now().toString();
        mockMvc.perform(get("/banco/activity")
                        .param("tipo", "RICHIESTA_PRESA_IN_CARICO")
                        .param("dal", today)
                        .param("al", today))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Presa in carico pratica")))
                .andExpect(content().string(containsString("R-00999")))
                .andExpect(content().string(containsString("operatore-banco")))
                .andExpect(content().string(not(containsString("opt-revocata"))));
    }

    @Test
    @WithMockUser(username = "amministratore-account", roles = "AMMINISTRATORE_ACCOUNT")
    void amministratoreVedeSoloEventiAccountEOpt() throws Exception {
        recorder.record(AuditEventType.OPT_REGISTRATA, "amministratore-account",
                AuditTargetType.OPT, UUID.randomUUID().toString(), "Associazione Sole");
        recorder.record(AuditEventType.RICHIESTA_ACCETTATA, "operatore-banco",
                AuditTargetType.PRATICA, UUID.randomUUID().toString(), "R-00888");

        mockMvc.perform(get("/admin/activity"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Registrazione OPT")))
                .andExpect(content().string(containsString("Associazione Sole")))
                .andExpect(content().string(not(containsString("R-00888"))));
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
    void parametriMalformatiNeiFiltriMostranoMessaggioSenzaPaginaErrore() throws Exception {
        mockMvc.perform(get("/banco/activity").param("dal", "2026-13-01"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Parametro di filtro non valido")));

        mockMvc.perform(get("/banco/activity").param("tipo", "EVENTO_INESISTENTE"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Parametro di filtro non valido")));
    }

    @Test
    @WithMockUser(username = "amministratore-account", roles = "AMMINISTRATORE_ACCOUNT")
    void mascheraTokenOLinkDiResetSenzaAnnullareOperazione() throws Exception {
        UUID optId = optRegistry.registerOpt(
                "Coop token=segreto123", "063049", "Via Roma 5", "CF1122334455", "Marco Neri");
        recorder.recordAt(
                AuditEventType.ACCOUNT_MODIFICATO,
                "amministratore-account",
                Instant.now(),
                AuditTargetType.ACCOUNT,
                UUID.randomUUID().toString(),
                "https://picus.example/password-reset?token=segreto");

        assertThat(optRegistry.details(optId).name()).isEqualTo("Coop token=segreto123");

        mockMvc.perform(get("/admin/activity"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Coop token=***")))
                .andExpect(content().string(containsString("[redacted]")))
                .andExpect(content().string(not(containsString("segreto123"))))
                .andExpect(content().string(not(containsString("token=segreto"))));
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
}