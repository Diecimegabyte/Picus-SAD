package picus.requests.web;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.UserRole;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;
import picus.catalog.api.CatalogQueryService;
import picus.requests.domain.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:outcome-flow", "picus.demo.offered-measures=true"})
@AutoConfigureMockMvc
@Transactional
class OutcomeNotificationFlowTests {
    static final UUID ALPHA=UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID BETA=UUID.fromString("22222222-2222-2222-2222-222222222222");
    static final UUID A=UUID.fromString("44444444-4444-4444-4444-444444444444");
    static final UUID B=UUID.fromString("55555555-5555-5555-5555-555555555555");
    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired ServiceRequestRepository requests;
    @Autowired OutcomeNotificationRepository notifications;
    @Autowired EntityManager em;
    // Solo fixture di test per verificare due utenti della stessa OPT, senza introdurre gestione account.
    @Autowired UserAccountRepository accounts;
    @Autowired PasswordEncoder encoder;
    UUID requestId;

    // «Altro da definire» è offerta da OPT Beta (dichiarazione demo US-05), Centro PICUS e Operatore demo.
    UUID altro() { return catalog.activeMeasures().stream().filter(m -> m.name().equals("Altro da definire")).findFirst().orElseThrow().id(); }

    @BeforeEach void request() {
        requestId=requests.save(new ServiceRequest(ALPHA,altro(),RecipientType.SINGOLO,"Nota riservata della pratica")).getId();
        reload();
    }
    void reload() { em.flush(); em.clear(); }
    void action(String operation, String parameter, String value) throws Exception {
        var call=post("/banco/requests/"+requestId+"/"+operation).with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf())
            .with(picus.requests.TestAppointments.params());
        if(parameter!=null) { call.param(parameter,value); }
        mvc.perform(call).andExpect(status().isFound());
        reload();
    }
    UUID propose(UUID provider) throws Exception {
        action("propose","providerId",provider.toString());
        return requests.findByIdForBanco(requestId).orElseThrow().getPendingProposalId();
    }
    /** Accettazione del Centro PICUS con l'appuntamento: l'OPT riceve l'esito e la notifica dell'appuntamento (US-42). */
    void accept() throws Exception {
        action("take-charge",null,null);
        UUID proposal=propose(A);
        action("accept","proposalId",proposal.toString());
    }

    @Test void onlyFinalOutcomeCreatesOneScopedNotificationAndIntermediateStepsStayPrivate() throws Exception {
        action("take-charge",null,null);
        UUID first=propose(A);
        assertThat(notifications.findByOrganizationId(ALPHA)).isEmpty();
        action("provider-refusal","proposalId",first.toString());
        assertThat(notifications.findByOrganizationId(ALPHA)).isEmpty();
        UUID second=propose(B);
        // L'OPT Beta risponde dal proprio account.
        mvc.perform(post("/opt/proposals/"+requestId+"/"+second+"/accept").with(picus.requests.TestAppointments.params()).with(user("operatore-opt-2").roles("OPERATORE_OPT")).with(csrf()))
            .andExpect(status().isFound());
        reload();
        assertThat(notifications.findByOrganizationId(ALPHA)).hasSize(1);
        assertThat(notifications.findByOrganizationId(BETA)).isEmpty();
        mvc.perform(get("/opt/notifications").with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(status().isOk()).andExpect(model().attribute("unseenCount",1L))
            .andExpect(content().string(containsString("Accettata")))
            .andExpect(content().string(containsString(requestId.toString())))
            .andExpect(content().string(not(containsString("Nota riservata della pratica"))))
            .andExpect(content().string(not(containsString("Centro PICUS"))))
            .andExpect(content().string(not(containsString("OPT Beta"))))
            .andExpect(content().string(not(containsString(first.toString()))));
        mvc.perform(post("/banco/requests/"+requestId+"/accept").with(picus.requests.TestAppointments.params()).with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf()).param("proposalId",second.toString()))
            .andExpect(status().isConflict());
        assertThat(notifications.findByOrganizationId(ALPHA)).hasSize(1);
    }

    @Test void finalRejectionIncludesOnlyTheFinalReasonAndAllowsANewRequest() throws Exception {
        action("take-charge",null,null);
        action("reject","reason","Nessuna soluzione disponibile");
        var notification=notifications.findByRequestIdAndOrganizationId(requestId,ALPHA).orElseThrow();
        assertThat(notification.getOutcome()).isEqualTo(RequestStatus.RIFIUTATA);
        mvc.perform(get("/opt/notifications").with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(status().isOk()).andExpect(content().string(containsString("Rifiutata")))
            .andExpect(content().string(containsString("Nessuna soluzione disponibile")));
        mvc.perform(post("/opt/requests").with(user("operatore-opt").roles("OPERATORE_OPT")).with(csrf())
                .param("measureId",altro().toString()).param("recipientType","SINGOLO").param("note","Nuovo bisogno"))
            .andExpect(status().isFound());
        assertThat(notifications.findByOrganizationId(ALPHA)).hasSize(1);
    }

    @Test void longRejectionReasonWithoutSpacesUsesWrappingClassesInDetailAndNotifications() throws Exception {
        String longWord = "a".repeat(300);
        action("take-charge", null, null);
        action("reject", "reason", longWord);
        mvc.perform(get("/opt/notifications").with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("class=\"notice-reason\">" + longWord + "</p>")));
        mvc.perform(get("/opt/requests/" + requestId).with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("class=\"rejection-reason\">" + longWord + "</p>")));
    }

    @Test void finalRejectionWithEmptyReasonShowsOutcomeWithoutReason() throws Exception {
        action("take-charge",null,null);
        action("reject","reason","");
        var notification=notifications.findByRequestIdAndOrganizationId(requestId,ALPHA).orElseThrow();
        assertThat(notification.getOutcome()).isEqualTo(RequestStatus.RIFIUTATA);
        assertThat(notification.getRejectionReason()).isNull();
        mvc.perform(get("/opt/notifications").with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(status().isOk()).andExpect(content().string(containsString("Rifiutata")))
            .andExpect(content().string(not(containsString("Motivazione"))));
    }

    @Test void betaCannotListOrMarkAlphaNotificationAndAbsentHasSameResponse() throws Exception {
        accept();
        mvc.perform(get("/opt/notifications").with(user("operatore-opt-2").roles("OPERATORE_OPT")))
            .andExpect(status().isOk()).andExpect(model().attribute("unseenCount",0L))
            .andExpect(content().string(not(containsString(requestId.toString()))));
        var denied=mvc.perform(post("/opt/notifications/"+requestId+"/seen").with(user("operatore-opt-2").roles("OPERATORE_OPT")).with(csrf()))
            .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();
        var absent=mvc.perform(post("/opt/notifications/"+UUID.randomUUID()+"/seen").with(user("operatore-opt-2").roles("OPERATORE_OPT")).with(csrf()))
            .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();
        assertThat(denied).isEqualTo(absent);
        UUID alphaUser=accounts.findByUsernameOrEmail("operatore-opt").orElseThrow().getId();
        assertThat(notifications.findByRequestIdAndOrganizationId(requestId,ALPHA).orElseThrow().isUnseenBy(alphaUser)).isTrue();
    }

    @Test void markAllSeenIsPersonalAndStaysInsideTheOrganization() throws Exception {
        accept();
        var colleague=accounts.save(new UserAccount("collega-opt-tutte","collega-opt-tutte@picus.example",encoder.encode(UUID.randomUUID().toString()),Role.OPERATORE_OPT,ALPHA,false));
        reload();
        // #149: un solo clic per tutte; la beta non tocca le notifiche di alpha.
        mvc.perform(post("/opt/notifications/seen").with(user("operatore-opt-2").roles("OPERATORE_OPT")).with(csrf()))
            .andExpect(status().isFound());
        reload();
        mvc.perform(post("/opt/notifications/seen").with(user("operatore-opt").roles("OPERATORE_OPT")).with(csrf()))
            .andExpect(status().isFound());
        reload();
        mvc.perform(get("/opt/notifications").with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(model().attribute("unseenCount",0L));
        mvc.perform(get("/opt/notifications").with(user("collega-opt-tutte").roles("OPERATORE_OPT")))
            .andExpect(model().attribute("unseenCount",2L));
        assertThat(colleague.getId()).isNotNull();
    }

    @Test void markAllSeenNeedsCsrf() throws Exception {
        mvc.perform(post("/opt/notifications/seen").with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(status().isForbidden());
    }

    @Test void seenIsPersonalIdempotentAndCannotBeSetForAnotherUser() throws Exception {
        accept();
        var colleague=accounts.save(new UserAccount("collega-opt","collega-opt@picus.example",encoder.encode(UUID.randomUUID().toString()),Role.OPERATORE_OPT,ALPHA,false));
        reload();
        mvc.perform(get("/opt/notifications").with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(model().attribute("unseenCount",2L));
        for(int i=0;i<2;i++) {
            mvc.perform(post("/opt/notifications/"+requestId+"/seen").with(user("operatore-opt").roles("OPERATORE_OPT")).with(csrf())
                    .param("userId",colleague.getId().toString()).param("organizationId",BETA.toString()))
                .andExpect(status().isFound());
            reload();
        }
        mvc.perform(get("/opt/notifications").with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(model().attribute("unseenCount",1L));
        mvc.perform(get("/opt/notifications").with(user("collega-opt").roles("OPERATORE_OPT")))
            .andExpect(model().attribute("unseenCount",2L));
        assertThat(notifications.findByOrganizationId(ALPHA)).hasSize(1);
    }

    @ParameterizedTest @EnumSource(UserRole.class)
    void roleMatrixForInboxAndSeen(UserRole role) throws Exception {
        accept();
        String name=switch(role) {
            case OPERATORE_OPT -> "operatore-opt";
            case OPERATORE_BANCO -> "operatore-banco";
            case OPERATORE_PAGATO_DAL_BANCO -> "operatore-pagato-dal-banco";
            case AMMINISTRATORE_ACCOUNT -> "amministratore-account";
        };
        boolean allowed=role==UserRole.OPERATORE_OPT;
        mvc.perform(get("/opt/notifications").with(user(name).roles(role.name())))
            .andExpect(allowed?status().isOk():status().isForbidden());
        mvc.perform(post("/opt/notifications/"+requestId+"/seen").with(user(name).roles(role.name())).with(csrf()))
            .andExpect(allowed?status().isFound():status().isForbidden());
    }

    @Test void authenticationAndCsrfAreRequiredAndGetDoesNotMarkSeen() throws Exception {
        accept();
        mvc.perform(get("/opt/notifications")).andExpect(status().is3xxRedirection());
        mvc.perform(post("/opt/notifications/"+requestId+"/seen").with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(status().isForbidden());
        mvc.perform(get("/opt/notifications").with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(model().attribute("unseenCount",2L));
    }

    @Test void loginDefaultsToOptAreaAndUnseenCountIsVisible() throws Exception {
        accept();
        var login=mvc.perform(formLogin().user("operatore-opt").password("picus-demo"))
                .andExpect(redirectedUrl("/opt")).andReturn();
        var session=(MockHttpSession)login.getRequest().getSession();
        mvc.perform(get("/opt").session(session)).andExpect(status().isOk())
                .andExpect(model().attribute("unseenCount",1L)).andExpect(content().string(containsString("Notifiche degli esiti")));
        mvc.perform(formLogin().user("operatore-banco").password("picus-demo"))
                .andExpect(redirectedUrl("/banco"));
        mvc.perform(formLogin().user("operatore-pagato-dal-banco").password("picus-demo"))
                .andExpect(redirectedUrl("/operatore"));
        mvc.perform(formLogin().user("amministratore-account").password("picus-demo"))
                .andExpect(redirectedUrl("/admin"));
    }

    @Test void loginPreservesSavedOptDestinationAndStillShowsNotificationEntry() throws Exception {
        accept();
        var initial=mvc.perform(get("/opt/requests/"+requestId)).andExpect(status().is3xxRedirection()).andReturn();
        var session=(MockHttpSession)initial.getRequest().getSession();
        mvc.perform(post("/login").session(session).with(csrf()).param("username","operatore-opt").param("password","picus-demo"))
            .andExpect(redirectedUrlPattern("**/opt/requests/"+requestId+"*"));
        mvc.perform(get("/opt/requests/"+requestId).session(session)).andExpect(status().isOk())
            .andExpect(model().attribute("unseenCount",1L)).andExpect(content().string(containsString("Notifiche degli esiti")));
    }
}
