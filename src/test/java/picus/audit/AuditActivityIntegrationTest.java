package picus.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import picus.audit.api.AuditTargetType;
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
    private OptRegistryService optRegistry;

    @Autowired
    private RequestService requestService;

    @Autowired
    private ServiceRequestRepository requestRepository;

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
    void rifiutaTokenOLinkDiResetNeiCampiAudit() {
        assertThatThrownBy(() -> recorder.recordAt(
                AuditEventType.ACCOUNT_MODIFICATO,
                "amministratore-account",
                Instant.now(),
                AuditTargetType.ACCOUNT,
                UUID.randomUUID().toString(),
                "https://picus.example/password-reset?token=segreto"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(AuditEventType.byScope(picus.audit.api.AuditScope.BANCO))
                .doesNotContain(AuditEventType.ACCOUNT_REVOCATO);
    }

    @Test
    @WithMockUser(username = "nopassword_coop", roles = "AMMINISTRATORE_ACCOUNT")
    void accettaUsernameENomiOptCheContengonoLaParolaPassword() throws Exception {
        optRegistry.registerOpt(
                "Coop Nopassword", "063049", "Via Roma 5", "CF1122334455", "Marco Neri");
        recorder.record(AuditEventType.ACCOUNT_OPT_CREATO, "nopassword_coop",
                AuditTargetType.ACCOUNT, UUID.randomUUID().toString(), "nopassword_coop");

        mockMvc.perform(get("/admin/activity"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Coop Nopassword")))
                .andExpect(content().string(containsString("nopassword_coop")));
    }
}