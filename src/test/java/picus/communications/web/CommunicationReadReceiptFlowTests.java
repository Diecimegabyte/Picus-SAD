package picus.communications.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.application.CommunicationService;
import picus.communications.application.CreateCommunicationCommand;
import picus.communications.domain.AudienceType;
import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.CommunicationRecipient;
import picus.communications.domain.CommunicationRecipientRepository;
import picus.communications.domain.RecipientKind;
import picus.identity.api.UserRole;

/**
 * Conferma di lettura e stato di lettura per il Banco (US-14, #18; ADR-010 §1, §4, §7; QS-09), con gli account
 * demo reali: data, ora e account della prima conferma, notifica visibile fino all'apertura, percentuale e
 * destinatari che non hanno confermato, registro che non cambia, isolamento tra OPT, ruoli e CSRF.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:comm-read-receipts")
@AutoConfigureMockMvc
@Transactional
class CommunicationReadReceiptFlowTests {

    private static final UUID OPT_ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OPT_BETA = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Autowired MockMvc mvc;
    @Autowired CommunicationService communications;
    @Autowired CommunicationRecipientRepository recipients;

    RequestPostProcessor optAlpha() { return user("operatore-opt").roles(UserRole.OPERATORE_OPT.name()); }
    RequestPostProcessor optBeta() { return user("operatore-opt-2").roles(UserRole.OPERATORE_OPT.name()); }
    RequestPostProcessor operator() { return user("operatore-pagato-dal-banco").roles(UserRole.OPERATORE_PAGATO_DAL_BANCO.name()); }
    RequestPostProcessor banco() { return user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name()); }
    RequestPostProcessor admin() { return user("amministratore-account").roles(UserRole.AMMINISTRATORE_ACCOUNT.name()); }

    private UUID send(String title, AudienceType audience, Set<UUID> excluded) {
        return communications.createCommunication(new CreateCommunicationCommand(
            title, "Scadenza ministeriale del 30 novembre.", audience, null, excluded,
            CommunicationCategory.INSTITUTIONAL, UUID.randomUUID()));
    }

    private CommunicationRecipient row(UUID id, RecipientKind kind, UUID recipientId) {
        return recipients.findByCommunicationIdAndRecipientKindAndRecipientId(id, kind, recipientId).orElseThrow();
    }

    private int recipientCount(UUID id) {
        return recipients.findByCommunicationIdOrderByDisplayNameAsc(id).size();
    }

    @Test
    void theRecipientConfirmsAndTheFirstConfirmationIsKeptWithDateAndAccount() throws Exception {
        UUID id = send("Scheda trimestrale", AudienceType.TUTTE_LE_OPT, Set.of());

        mvc.perform(post("/communications/{id}/open", id).with(optAlpha()).with(csrf()));
        mvc.perform(get("/communications/{id}", id).with(optAlpha()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Confermo di aver letto")))
            .andExpect(content().string(containsString("/communications/" + id + "/confirm")));
        mvc.perform(get("/communications").with(optAlpha()))
            .andExpect(content().string(containsString("Lettura da confermare")));

        mvc.perform(post("/communications/{id}/confirm", id).with(optAlpha()).with(csrf()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/communications/" + id))
            .andExpect(flash().attribute("success", containsString("Lettura confermata")));
        CommunicationRecipient confirmed = row(id, RecipientKind.OPT, OPT_ALPHA);
        Instant first = confirmed.getConfirmedAt();
        UUID by = confirmed.getConfirmedByAccountId();
        assertThat(first).isNotNull();
        assertThat(by).isNotNull();

        // Un secondo POST non cambia data e account della prima conferma: il registro resta quello.
        mvc.perform(post("/communications/{id}/confirm", id).with(optAlpha()).with(csrf()))
            .andExpect(status().is3xxRedirection());
        assertThat(row(id, RecipientKind.OPT, OPT_ALPHA).getConfirmedAt()).isEqualTo(first);
        assertThat(row(id, RecipientKind.OPT, OPT_ALPHA).getConfirmedByAccountId()).isEqualTo(by);

        mvc.perform(get("/communications/{id}", id).with(optAlpha()))
            .andExpect(content().string(not(containsString("Confermo di aver letto"))));
        mvc.perform(get("/communications").with(optAlpha()))
            .andExpect(content().string(not(containsString("Lettura da confermare"))));
    }

    @Test
    void confirmingWithoutOpeningRecordsTheOpeningTooAndTurnsOffTheNotification() throws Exception {
        UUID id = send("Conferma diretta", AudienceType.TUTTE_LE_OPT, Set.of());

        // La notifica resta visibile finché la comunicazione non è letta.
        mvc.perform(get("/opt").with(optAlpha()))
            .andExpect(content().string(containsString(", 1 da gestire")));

        mvc.perform(post("/communications/{id}/confirm", id).with(optAlpha()).with(csrf()))
            .andExpect(status().is3xxRedirection());
        CommunicationRecipient r = row(id, RecipientKind.OPT, OPT_ALPHA);
        assertThat(r.isOpened()).isTrue();
        assertThat(r.isConfirmed()).isTrue();
        assertThat(r.getOpenedAt()).isEqualTo(r.getConfirmedAt());

        mvc.perform(get("/opt").with(optAlpha()))
            .andExpect(content().string(not(containsString(", 1 da gestire"))));
    }

    @Test
    void theBancoSeesThePercentageAndWhoHasNotConfirmedCountingOnlyConfirmations() throws Exception {
        UUID id = send("Raccolta di dicembre", AudienceType.TUTTE_LE_OPT, Set.of());
        int total = recipientCount(id);
        assertThat(total).isGreaterThanOrEqualTo(2);

        mvc.perform(get("/banco/communications/{id}", id).with(banco()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("0%")))
            .andExpect(content().string(containsString("Non hanno ancora confermato (" + total + ")")))
            .andExpect(content().string(containsString("OPT Alpha")))
            .andExpect(content().string(containsString("OPT Beta")));

        // Beta apre soltanto: non conta come prova di lettura.
        mvc.perform(post("/communications/{id}/open", id).with(optBeta()).with(csrf()));
        mvc.perform(post("/communications/{id}/confirm", id).with(optAlpha()).with(csrf()));

        int percent = 100 / total;
        mvc.perform(get("/banco/communications/{id}", id).with(banco()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString(percent + "%")))
            .andExpect(content().string(containsString("hanno confermato la lettura 1 destinatari su " + total + ".")))
            .andExpect(content().string(containsString("Non hanno ancora confermato (" + (total - 1) + ")")))
            .andExpect(content().string(containsString("senza conferma")))
            .andExpect(content().string(containsString("Registro di lettura")));

        mvc.perform(get("/banco/communications/sent").with(banco()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("1 su " + total + " (" + percent + "%)")))
            .andExpect(content().string(containsString("/banco/communications/" + id)));
    }

    @Test
    void operatorsConfirmTheirOwnCommunications() throws Exception {
        UUID id = send("Turni di dicembre", AudienceType.TUTTI_GLI_OPERATORI, Set.of());

        mvc.perform(post("/communications/{id}/confirm", id).with(operator()).with(csrf()))
            .andExpect(status().is3xxRedirection());
        mvc.perform(get("/banco/communications/{id}", id).with(banco()))
            .andExpect(content().string(containsString("hanno confermato la lettura 1 destinatari su " + recipientCount(id) + ".")));
        // Un'OPT non è destinataria di una comunicazione per gli operatori.
        mvc.perform(post("/communications/{id}/confirm", id).with(optAlpha()).with(csrf()))
            .andExpect(status().isNotFound());
    }

    @Test
    void anotherOptCannotConfirmAndGetsAUniform404() throws Exception {
        UUID id = send("Solo per Alpha", AudienceType.TUTTE_LE_OPT, Set.of(OPT_BETA));

        mvc.perform(post("/communications/{id}/confirm", id).with(optBeta()).with(csrf()))
            .andExpect(status().isNotFound());
        mvc.perform(post("/communications/{id}/confirm", UUID.randomUUID()).with(optAlpha()).with(csrf()))
            .andExpect(status().isNotFound());
        assertThat(row(id, RecipientKind.OPT, OPT_ALPHA).isConfirmed()).isFalse();
    }

    @Test
    void onlyRecipientsConfirmOnlyTheBancoSeesTheStatisticsAndCsrfIsRequired() throws Exception {
        UUID id = send("Ruoli", AudienceType.TUTTE_LE_OPT, Set.of());

        mvc.perform(post("/communications/{id}/confirm", id).with(optAlpha()))
            .andExpect(status().isForbidden());
        mvc.perform(post("/communications/{id}/confirm", id).with(banco()).with(csrf()))
            .andExpect(status().isForbidden());
        mvc.perform(post("/communications/{id}/confirm", id).with(admin()).with(csrf()))
            .andExpect(status().isForbidden());
        assertThat(row(id, RecipientKind.OPT, OPT_ALPHA).isConfirmed()).isFalse();

        mvc.perform(get("/banco/communications/{id}", id).with(optAlpha())).andExpect(status().isForbidden());
        mvc.perform(get("/banco/communications/{id}", id).with(operator())).andExpect(status().isForbidden());
        mvc.perform(get("/banco/communications/{id}", id).with(admin())).andExpect(status().isForbidden());
        mvc.perform(get("/banco/communications/{id}", UUID.randomUUID()).with(banco())).andExpect(status().isNotFound());
    }
}
