package picus.communications.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.api.RecipientGroupQueryService;
import picus.communications.api.RecipientGroupSummaryView;
import picus.communications.application.CommunicationService;
import picus.communications.application.CommunicationSummaryView;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;

/**
 * Invio a un gruppo con esclusioni puntuali (US-24 AC 3, passo 4 di ADR-010), sui gruppi e sulle OPT demo.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:comm-group-send")
@AutoConfigureMockMvc
@Transactional
class GroupCommunicationFlowTests {

    private static final UUID OPT_ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID SANTA_LUCIA = UUID.fromString("a0000000-0000-4000-8000-000000000001");
    private static final UUID SAN_VITO = UUID.fromString("a0000000-0000-4000-8000-000000000002");

    @Autowired MockMvc mvc;
    @Autowired CommunicationService communications;
    @Autowired RecipientGroupQueryService groups;
    @Autowired IdentityQueryService identity;

    RequestPostProcessor banco() {
        return user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name());
    }

    UUID group(String name) {
        return groups.findAllGroups().stream().filter(g -> g.name().equals(name))
            .map(RecipientGroupSummaryView::id).findFirst().orElseThrow();
    }

    @Test
    void sendToAGroupWithAnExclusionReachesOnlyTheOthers() throws Exception {
        mvc.perform(post("/banco/communications").with(banco()).with(csrf())
                .param("title", "Raccolta alimentare di dicembre")
                .param("content", "Vi aspettiamo sabato al centro di raccolta.")
                .param("category", "INSTITUTIONAL")
                .param("audience", "GRUPPO")
                .param("groupId", group("Parrocchie").toString())
                .param("excludedIds", SAN_VITO.toString()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/banco/communications"))
            .andExpect(flash().attribute("success", containsString("Raccolta alimentare di dicembre")));

        assertThat(titles(communications.listForOrganization(OPT_ALPHA))).contains("Raccolta alimentare di dicembre");
        assertThat(titles(communications.listForOrganization(SANTA_LUCIA))).contains("Raccolta alimentare di dicembre");
        assertThat(titles(communications.listForOrganization(SAN_VITO))).doesNotContain("Raccolta alimentare di dicembre");
        // Un'OPT fuori dal gruppo non la riceve.
        UUID betaComune = UUID.fromString("22222222-2222-2222-2222-222222222222");
        assertThat(titles(communications.listForOrganization(betaComune))).doesNotContain("Raccolta alimentare di dicembre");

        mvc.perform(get("/banco/communications/sent").with(banco()))
            .andExpect(content().string(containsString("Gruppo «Parrocchie», tranne 1")));
    }

    @Test
    void sendToAGroupOfOperatorsReachesTheOperator() throws Exception {
        UUID operator = identity.findActiveOperators().get(0).id();

        mvc.perform(post("/banco/communications").with(banco()).with(csrf())
                .param("title", "Turni di dicembre")
                .param("content", "Il calendario è disponibile in sede.")
                .param("category", "INSTITUTIONAL")
                .param("audience", "GRUPPO")
                .param("groupId", group("Operatori interni").toString()))
            .andExpect(status().is3xxRedirection());

        assertThat(titles(communications.listForOperator(operator))).contains("Turni di dicembre");
        assertThat(titles(communications.listForOrganization(OPT_ALPHA))).doesNotContain("Turni di dicembre");
    }

    @Test
    void groupIsRequiredWhenSendingToAGroup() throws Exception {
        mvc.perform(post("/banco/communications").with(banco()).with(csrf())
                .param("title", "Senza gruppo")
                .param("content", "Testo")
                .param("category", "INSTITUTIONAL")
                .param("audience", "GRUPPO"))
            .andExpect(status().isOk())
            .andExpect(model().attributeHasFieldErrors("form", "groupId"));
    }

    @Test
    void excludingEveryoneIsRefusedAndNothingIsSent() throws Exception {
        UUID operator = identity.findActiveOperators().get(0).id();

        mvc.perform(post("/banco/communications").with(banco()).with(csrf())
                .param("title", "Nessuno")
                .param("content", "Testo")
                .param("category", "INSTITUTIONAL")
                .param("audience", "GRUPPO")
                .param("groupId", group("Operatori interni").toString())
                .param("excludedIds", operator.toString()))
            .andExpect(status().isOk())
            .andExpect(model().attributeHasErrors("form"))
            .andExpect(content().string(containsString("Hai escluso tutti i destinatari")));

        assertThat(titles(communications.listAllForBanco())).doesNotContain("Nessuno");
    }

    @Test
    void sendFormOffersGroupsAndExclusions() throws Exception {
        mvc.perform(get("/banco/communications").with(banco()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Parrocchie (3 OPT)")))
            .andExpect(content().string(containsString("Operatori interni (1 operatore)")))
            .andExpect(content().string(containsString("Escludi qualcuno da questo invio")))
            .andExpect(content().string(containsString("data-choice=\"" + group("Parrocchie") + "\"")))
            .andExpect(content().string(containsString("/js/communication-form.js")))
            .andExpect(content().string(containsString("href=\"/banco/communications\"")));
    }

    @Test
    void onlyBancoCanSend() throws Exception {
        mvc.perform(post("/banco/communications").with(user("operatore-opt").roles(UserRole.OPERATORE_OPT.name())).with(csrf())
                .param("title", "Intrusa").param("content", "Testo").param("category", "INSTITUTIONAL").param("audience", "TUTTE_LE_OPT"))
            .andExpect(status().isForbidden());
        mvc.perform(post("/banco/communications").with(banco())
                .param("title", "Senza CSRF").param("content", "Testo").param("category", "INSTITUTIONAL").param("audience", "TUTTE_LE_OPT"))
            .andExpect(status().isForbidden());
    }

    @Test
    void theSameFormSentTwiceCreatesOneCommunication() throws Exception {
        mvc.perform(get("/banco/communications").with(banco()))
            .andExpect(content().string(containsString("name=\"communicationId\"")));

        UUID sendId = UUID.randomUUID();
        for (int i = 0; i < 2; i++) {   // doppio clic: due POST con lo stesso id
            mvc.perform(post("/banco/communications").with(banco()).with(csrf())
                    .param("title", "Inviata una volta sola")
                    .param("content", "Testo.")
                    .param("category", "INSTITUTIONAL")
                    .param("audience", "TUTTE_LE_OPT")
                    .param("communicationId", sendId.toString()))
                .andExpect(redirectedUrl("/banco/communications"))
                .andExpect(flash().attribute("success", containsString("Inviata una volta sola")));
        }

        assertThat(titles(communications.listAllForBanco())).containsOnlyOnce("Inviata una volta sola");
        assertThat(titles(communications.listForOrganization(OPT_ALPHA))).containsOnlyOnce("Inviata una volta sola");
    }

    @Test
    void aDifferentTextWithAnIdAlreadyUsedIsNotConfirmedAndGetsANewId() throws Exception {
        UUID sendId = UUID.randomUUID();
        mvc.perform(post("/banco/communications").with(banco()).with(csrf())
                .param("title", "Prima stesura").param("content", "Testo.").param("category", "INSTITUTIONAL")
                .param("audience", "TUTTE_LE_OPT").param("communicationId", sendId.toString()))
            .andExpect(redirectedUrl("/banco/communications"));

        // Risposta persa: il Banco riscrive il modulo e lo reinvia con lo stesso id.
        var retry = mvc.perform(post("/banco/communications").with(banco()).with(csrf())
                .param("title", "Seconda stesura").param("content", "Testo corretto.").param("category", "INSTITUTIONAL")
                .param("audience", "TUTTE_LE_OPT").param("communicationId", sendId.toString()))
            .andExpect(status().isOk())
            .andExpect(flash().attributeCount(0))
            .andExpect(content().string(containsString("risulta già inviata con dati diversi")))
            .andExpect(content().string(containsString("Seconda stesura")))
            .andReturn();

        UUID newId = ((CreateCommunicationForm) retry.getModelAndView().getModel().get("form")).communicationId();
        assertThat(newId).isNotNull().isNotEqualTo(sendId);
        assertThat(retry.getResponse().getContentAsString()).contains(newId.toString());
        assertThat(titles(communications.listAllForBanco())).contains("Prima stesura").doesNotContain("Seconda stesura");
    }

    @Test
    void changingOnlyTheRecipientsWithAnIdAlreadyUsedIsNotConfirmed() throws Exception {
        UUID sendId = UUID.randomUUID();
        mvc.perform(post("/banco/communications").with(banco()).with(csrf())
                .param("title", "Stesso testo").param("content", "Testo.").param("category", "INSTITUTIONAL")
                .param("audience", "TUTTE_LE_OPT").param("communicationId", sendId.toString()))
            .andExpect(redirectedUrl("/banco/communications"));

        // Stesso id e stesso testo, ma ora agli operatori: non è un reinvio, non va confermato.
        mvc.perform(post("/banco/communications").with(banco()).with(csrf())
                .param("title", "Stesso testo").param("content", "Testo.").param("category", "INSTITUTIONAL")
                .param("audience", "TUTTI_GLI_OPERATORI").param("communicationId", sendId.toString()))
            .andExpect(status().isOk())
            .andExpect(flash().attributeCount(0))
            .andExpect(content().string(containsString("risulta già inviata con dati diversi")))
            .andExpect(content().string(containsString("premi di nuovo «Invia»")));

        assertThat(titles(communications.listAllForBanco())).containsOnlyOnce("Stesso testo");
    }

    private static java.util.List<String> titles(java.util.List<CommunicationSummaryView> list) {
        return list.stream().map(CommunicationSummaryView::title).toList();
    }
}
