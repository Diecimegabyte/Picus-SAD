package picus.requests.web;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.UserRole;
import picus.catalog.api.CatalogQueryService;
import picus.requests.domain.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:request-flow")
@AutoConfigureMockMvc
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class RequestFlowTests {
    static final UUID ALPHA=UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID BETA=UUID.fromString("22222222-2222-2222-2222-222222222222");
    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired ServiceRequestRepository repository;
    ServiceRequest alpha, beta;

    // «Altro da definire» è offerta da tutti e tre gli erogatori demo (vedi DemoProvidersInitializer).
    UUID altro() { return catalog.activeMeasures().stream().filter(m -> m.name().equals("Altro da definire")).findFirst().orElseThrow().id(); }

    @BeforeEach void data() throws InterruptedException {
        alpha=repository.save(new ServiceRequest(ALPHA,altro(),RecipientType.SINGOLO,"Bisogno Alpha"));
        // createdAt uguali su Windows: l'ordine FIFO dipenderebbe dall'UUID casuale.
        Thread.sleep(5);
        beta=repository.save(new ServiceRequest(BETA,altro(),RecipientType.NUCLEO,"Contenuto riservato Beta"));
    }
    static RequestPostProcessor as(UserRole role) {
        String username=switch(role) {
            case OPERATORE_OPT -> "operatore-opt";
            case OPERATORE_BANCO -> "operatore-banco";
            case OPERATORE_PAGATO_DAL_BANCO -> "operatore-pagato-dal-banco";
            case AMMINISTRATORE_ACCOUNT -> "amministratore-account";
        };
        return user(username).roles(role.name());
    }
    RequestPostProcessor opt() { return as(UserRole.OPERATORE_OPT); }
    RequestPostProcessor banco() { return as(UserRole.OPERATORE_BANCO); }

    @Test void optAlphaCannotFindOptBetaRequestById(CapturedOutput output) throws Exception {
        var forbidden=mvc.perform(get("/opt/requests/"+beta.getId()).with(opt()))
            .andExpect(status().isNotFound()).andExpect(content().string(not(containsString("Contenuto riservato Beta"))))
            .andReturn().getResponse().getContentAsString();
        var missing=mvc.perform(get("/opt/requests/"+UUID.randomUUID()).with(opt()))
            .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();
        assertThat(forbidden).isEqualTo(missing);
        assertThat(output).contains("LETTURA_NEGATA_O_ASSENTE").doesNotContain("Contenuto riservato Beta");
    }

    @Test void listsAndDetailsAreScopedInBothDirections() throws Exception {
        mvc.perform(get("/opt/requests").with(opt())).andExpect(status().isOk())
            .andExpect(content().string(containsString(alpha.getId().toString())))
            .andExpect(content().string(not(containsString(beta.getId().toString()))));
        mvc.perform(get("/opt/requests/"+alpha.getId()).with(opt())).andExpect(status().isOk());
        mvc.perform(get("/opt/requests/"+alpha.getId()).with(user("operatore-opt-2").roles("OPERATORE_OPT")))
            .andExpect(status().isNotFound());
        mvc.perform(get("/opt/requests/"+beta.getId()).with(user("operatore-opt-2").roles("OPERATORE_OPT")))
            .andExpect(status().isOk());
    }

    @Test void newRequestFormOffersTheCatalogMeasures() throws Exception {
        mvc.perform(get("/opt/requests/new").with(opt())).andExpect(status().isOk())
            .andExpect(content().string(containsString("Accoglienza e ascolto")))
            .andExpect(content().string(containsString("Sostegno psicologico")))
            .andExpect(content().string(containsString("Tutela legale")));
    }

    @Test void organizationFromFormCannotOverrideAuthenticatedOrganization() throws Exception {
        mvc.perform(get("/opt/requests/new").with(opt())).andExpect(status().isOk())
            .andExpect(content().string(containsString("Non inserire nomi")));
        mvc.perform(post("/opt/requests").with(opt()).with(csrf())
            .param("measureId",altro().toString()).param("recipientType","NUCLEO")
            .param("note","Nuova richiesta").param("organizationId",BETA.toString()))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("/opt/requests/*"));
        assertThat(repository.findByOrganizationId(ALPHA)).hasSize(2);
        assertThat(repository.findByOrganizationId(BETA)).hasSize(1);
    }

    @Test void invalidFormAndFiscalCodeDoNotSaveAnything() throws Exception {
        for(String note:List.of("", "CF RSSMRA85T10A562S", "x".repeat(1001),
                "Recapito \"nome cognome\"@example.org", "Recapito nome@[192.0.2.1]", "Recapito nome@[IPv6:2001:db8::1]")) {
            mvc.perform(post("/opt/requests").with(opt()).with(csrf())
                .param("measureId",altro().toString()).param("recipientType","SINGOLO").param("note",note))
                .andExpect(status().isOk()).andExpect(view().name("requests/new")).andExpect(model().hasErrors());
        }
        mvc.perform(post("/opt/requests").with(opt()).with(csrf()).param("note","Nota"))
            .andExpect(model().hasErrors());
        mvc.perform(post("/opt/requests").with(opt()).with(csrf())
            .param("measureId",UUID.randomUUID().toString()).param("recipientType","SINGOLO").param("note","Nota"))
            .andExpect(model().hasErrors());
        assertThat(repository.findByOrganizationId(ALPHA)).hasSize(1);
    }

    @Test void newRequestFormShowsPrivacyNoticeAndNoteHint() throws Exception {
        mvc.perform(get("/opt/requests/new").with(opt())).andExpect(status().isOk())
            .andExpect(content().string(containsString("role=\"note\"")))
            .andExpect(content().string(containsString("Non inserire nomi")))
            .andExpect(content().string(containsString("id=\"note-hint\"")))
            .andExpect(content().string(containsString("Descrivi il bisogno, non la persona")));
    }

    @Test void fiscalCodeInNoteShowsErrorUnderNoteField() throws Exception {
        mvc.perform(post("/opt/requests").with(opt()).with(csrf())
            .param("measureId",altro().toString()).param("recipientType","SINGOLO")
            .param("note","CF RSSMRA85T10A562S"))
            .andExpect(status().isOk()).andExpect(view().name("requests/new"))
            .andExpect(model().attributeHasFieldErrors("form","note"))
            .andExpect(content().string(containsString("id=\"note-error\"")))
            .andExpect(content().string(containsString("contenere codici fiscali")));
    }

    @Test void csrfAndAuthenticationAreRequired() throws Exception {
        mvc.perform(post("/opt/requests").with(opt())).andExpect(status().isForbidden());
        mvc.perform(get("/opt/requests")).andExpect(status().is3xxRedirection());
        mvc.perform(post("/banco/requests/"+alpha.getId()+"/take-charge").with(banco()))
            .andExpect(status().isForbidden());
        assertThat(alpha.getStatus()).isEqualTo(RequestStatus.INVIATA);
    }

    static Stream<Arguments> readMatrix() {
        return Stream.of(UserRole.values()).flatMap(role -> Stream.of(
            Arguments.of(role,"/opt/requests",role==UserRole.OPERATORE_OPT),
            Arguments.of(role,"/opt/requests/new",role==UserRole.OPERATORE_OPT),
            Arguments.of(role,"/opt/requests/ID",role==UserRole.OPERATORE_OPT),
            Arguments.of(role,"/banco/requests",role==UserRole.OPERATORE_BANCO),
            Arguments.of(role,"/banco/requests/ID",role==UserRole.OPERATORE_BANCO)));
    }
    @ParameterizedTest(name="{0} legge {1}: {2}") @MethodSource("readMatrix")
    void readRoleFunctionMatrix(UserRole role,String path,boolean allowed) throws Exception {
        mvc.perform(get(path.replace("ID",alpha.getId().toString())).with(as(role)))
            .andExpect(allowed?status().isOk():status().isForbidden());
    }

    static Stream<Arguments> writeMatrix() {
        return Stream.of(UserRole.values()).flatMap(role -> Stream.of("take-charge","propose","provider-refusal","accept","reject")
            .map(operation -> Arguments.of(role,operation,role==UserRole.OPERATORE_BANCO)));
    }
    @ParameterizedTest(name="{0} esegue {1}: {2}") @MethodSource("writeMatrix")
    void writeRoleFunctionMatrix(UserRole role,String operation,boolean allowed) throws Exception {
        if(!operation.equals("take-charge")) { alpha.takeCharge(); }
        if(operation.equals("provider-refusal")||operation.equals("accept")) {
            alpha.proposeToProvider(UUID.fromString("44444444-4444-4444-4444-444444444444"));
        }
        mvc.perform(post("/banco/requests/"+alpha.getId()+"/"+operation).with(as(role)).with(csrf())
            .with(picus.requests.TestAppointments.params())
            .param("providerId",UUID.fromString("44444444-4444-4444-4444-444444444444").toString())
            .param("proposalId",String.valueOf(alpha.getPendingProposalId())).param("reason","Non disponibile"))
            .andExpect(allowed?status().is3xxRedirection():status().isForbidden());
    }

    @Test void bancoLifecycleAndIntermediateRefusal(CapturedOutput output) throws Exception {
        action("take-charge");action("propose");action("provider-refusal");
        assertThat(alpha.getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        action("propose");action("accept");
        assertThat(alpha.getStatus()).isEqualTo(RequestStatus.ACCETTATA);
        mvc.perform(get("/opt/requests/"+alpha.getId()).with(opt())).andExpect(status().isOk())
            .andExpect(content().string(containsString("Accettata")))
            .andExpect(content().string(not(containsString(UUID.fromString("44444444-4444-4444-4444-444444444444").toString()))));
        assertThat(output).contains("evento=ACCETTATA").doesNotContain("Bisogno Alpha");
    }
    void action(String operation) throws Exception {
        mvc.perform(post("/banco/requests/"+alpha.getId()+"/"+operation).with(banco()).with(csrf())
            .with(picus.requests.TestAppointments.params())
            .param("providerId",UUID.fromString("44444444-4444-4444-4444-444444444444").toString())
            .param("proposalId",String.valueOf(alpha.getPendingProposalId())))
            .andExpect(status().is3xxRedirection());
    }

    @Test void invalidStatesAndUnknownIdsReturnControlledErrors() throws Exception {
        mvc.perform(post("/banco/requests/"+alpha.getId()+"/accept").with(picus.requests.TestAppointments.params()).with(banco()).with(csrf())
            .param("proposalId",UUID.randomUUID().toString())).andExpect(status().isConflict());
        mvc.perform(get("/banco/requests/"+UUID.randomUUID()).with(banco())).andExpect(status().isNotFound());
        mvc.perform(post("/banco/requests/"+UUID.randomUUID()+"/take-charge").with(banco()).with(csrf())).andExpect(status().isNotFound());
        alpha.takeCharge();
        mvc.perform(post("/banco/requests/"+alpha.getId()+"/reject").with(banco()).with(csrf()).param("reason","x".repeat(501)))
            .andExpect(status().is3xxRedirection())
            .andExpect(flash().attributeExists("error"));
        mvc.perform(post("/banco/requests/"+alpha.getId()+"/reject").with(banco()).with(csrf()).param("reason","Nessuna disponibilità"))
            .andExpect(status().is3xxRedirection());
        mvc.perform(get("/opt/requests/"+alpha.getId()).with(opt())).andExpect(status().isOk())
            .andExpect(content().string(containsString("Nessuna disponibilità")));
    }


    static Stream<UserRole> roles() { return Stream.of(UserRole.values()); }

    @ParameterizedTest(name="{0} invia una richiesta") @MethodSource("roles")
    void onlyOptCanSubmit(UserRole role) throws Exception {
        mvc.perform(post("/opt/requests").with(as(role)).with(csrf())
            .param("measureId",altro().toString())
            .param("recipientType","SINGOLO").param("note","Sostegno richiesto"))
            .andExpect(role==UserRole.OPERATORE_OPT?status().is3xxRedirection():status().isForbidden());
        assertThat(repository.findByOrganizationId(ALPHA)).hasSize(role==UserRole.OPERATORE_OPT?2:1);
    }

    @Test void queryParameterCannotSelectAnotherOpt() throws Exception {
        mvc.perform(get("/opt/requests").with(opt()).param("organizationId",BETA.toString()))
            .andExpect(status().isOk())
            .andExpect(content().string(not(containsString(beta.getId().toString()))));
    }

    @Test void operatoreCannotSeeOptRequests() throws Exception {
        for(String path:List.of("/opt/requests","/banco/requests","/operatore/tasks","/operatore/completed")) {
            mvc.perform(get(path).with(as(UserRole.OPERATORE_PAGATO_DAL_BANCO)))
                .andExpect(status().isForbidden())
                .andExpect(content().string(not(containsString(alpha.getId().toString()))));
        }
    }
}
