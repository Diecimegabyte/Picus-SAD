package picus.communications.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
 * Area comunicazioni dei destinatari (US-12d, #147; ADR-010 §1, §4, §5, §7), con gli account demo reali:
 * snapshot dei destinatari, isolamento tra OPT, 404 uniforme, ruoli, apertura via POST e badge.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:comm-inbox")
@AutoConfigureMockMvc
@Transactional
class CommunicationInboxFlowTests {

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
            title, "Primo paragrafo.\n\nSecondo paragrafo.", audience, null, excluded,
            CommunicationCategory.INSTITUTIONAL, UUID.randomUUID()));
    }

    private CommunicationRecipient alphaRow(UUID id) {
        return recipients.findByCommunicationIdAndRecipientKindAndRecipientId(id, RecipientKind.OPT, OPT_ALPHA).orElseThrow();
    }

    @Test
    void optReadsACommunicationAndTheOpeningIsRecordedOnlyByThePost() throws Exception {
        UUID id = send("Raccolta di dicembre", AudienceType.TUTTE_LE_OPT, Set.of());

        mvc.perform(get("/communications").with(optAlpha()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Raccolta di dicembre")))
            .andExpect(content().string(containsString("Da leggere")))
            .andExpect(content().string(containsString("1 comunicazione da leggere.")))
            .andExpect(content().string(containsString("/communications/" + id + "/open")));

        // Il GET del dettaglio è di sola lettura: non spegne l'avviso (ADR-010 §7).
        mvc.perform(get("/communications/{id}", id).with(optAlpha()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Banco, Centro Operativo Regionale")))
            .andExpect(content().string(containsString("Secondo paragrafo.")))
            .andExpect(content().string(containsString("Non ancora")));
        assertThat(alphaRow(id).isOpened()).isFalse();

        mvc.perform(post("/communications/{id}/open", id).with(optAlpha()).with(csrf()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/communications/" + id));
        Instant first = alphaRow(id).getOpenedAt();
        assertThat(first).isNotNull();

        // Una seconda apertura non cambia data e account della prima.
        mvc.perform(post("/communications/{id}/open", id).with(optAlpha()).with(csrf()))
            .andExpect(status().is3xxRedirection());
        assertThat(alphaRow(id).getOpenedAt()).isEqualTo(first);

        mvc.perform(get("/communications").with(optAlpha()))
            .andExpect(content().string(containsString("Nessuna comunicazione da leggere.")))
            .andExpect(content().string(not(containsString("Da leggere"))));
    }

    @Test
    void anotherOptNeitherSeesNorOpensItAndGetsAUniform404() throws Exception {
        UUID id = send("Solo per Alpha", AudienceType.TUTTE_LE_OPT, Set.of(OPT_BETA));

        mvc.perform(get("/communications").with(optBeta()))
            .andExpect(status().isOk())
            .andExpect(content().string(not(containsString("Solo per Alpha"))));
        mvc.perform(get("/communications/{id}", id).with(optBeta())).andExpect(status().isNotFound());
        mvc.perform(post("/communications/{id}/open", id).with(optBeta()).with(csrf())).andExpect(status().isNotFound());
        // Stessa risposta per una comunicazione che non esiste.
        mvc.perform(get("/communications/{id}", UUID.randomUUID()).with(optAlpha())).andExpect(status().isNotFound());

        mvc.perform(get("/communications/{id}", id).with(optAlpha())).andExpect(status().isOk());
    }

    @Test
    void recipientsAreFixedWhenSending() {
        UUID id = send("Tutte le OPT di oggi", AudienceType.TUTTE_LE_OPT, Set.of());

        assertThat(recipients.findByCommunicationIdAndRecipientKindAndRecipientId(id, RecipientKind.OPT, OPT_ALPHA)).isPresent();
        // Un'OPT che non c'era all'invio non vede la comunicazione: la visibilità non si calcola più alla lettura.
        assertThat(communications.listForOrganization(UUID.randomUUID())).isEmpty();
    }

    @Test
    void operatorsSeeTheirCommunicationsAndOptsDoNot() throws Exception {
        UUID id = send("Turni di dicembre", AudienceType.TUTTI_GLI_OPERATORI, Set.of());

        mvc.perform(get("/communications").with(operator()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Turni di dicembre")));
        mvc.perform(get("/communications/{id}", id).with(optAlpha())).andExpect(status().isNotFound());
    }

    @Test
    void onlyOptsAndOperatorsHaveTheArea() throws Exception {
        mvc.perform(get("/communications").with(banco())).andExpect(status().isForbidden());
        mvc.perform(get("/communications").with(admin())).andExpect(status().isForbidden());
        UUID id = send("Senza CSRF", AudienceType.TUTTE_LE_OPT, Set.of());
        mvc.perform(post("/communications/{id}/open", id).with(optAlpha())).andExpect(status().isForbidden());
        assertThat(alphaRow(id).isOpened()).isFalse();
    }

    @Test
    void theMenuShowsTheAreaWithTheUnreadBadge() throws Exception {
        send("Avviso per il menu", AudienceType.TUTTE_LE_OPT, Set.of());

        mvc.perform(get("/opt").with(optAlpha()))
            .andExpect(content().string(containsString("href=\"/communications\"")))
            .andExpect(content().string(containsString("Comunicazioni")))
            .andExpect(content().string(containsString(", 1 da gestire")));
        mvc.perform(get("/operatore").with(operator()))
            .andExpect(content().string(containsString("href=\"/communications\"")));
    }
}
