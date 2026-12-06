package picus.requests.web;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.requests.domain.*;

/** Evidenza dimostrativa dello stack #70: sessioni reali e due OPT; non chiude da sola l'issue #45. */
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:walking-mvp", "picus.demo.offered-measures=true"})
@AutoConfigureMockMvc
@Transactional
class WalkingMvpFlowTests {
    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired ServiceRequestRepository requests;
    @Autowired OutcomeNotificationRepository notifications;
    @Autowired EntityManager em;
    static final UUID ALPHA=UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID A=UUID.fromString("44444444-4444-4444-4444-444444444444");
    static final UUID B=UUID.fromString("55555555-5555-5555-5555-555555555555");

    MockHttpSession login(String name) throws Exception {
        return (MockHttpSession)mvc.perform(formLogin().user(name).password("picus-demo"))
            .andExpect(status().isFound()).andReturn().getRequest().getSession();
    }
    void reload() { em.flush(); em.clear(); }
    void banco(MockHttpSession session,UUID id,String operation,String key,String value) throws Exception {
        var call=post("/banco/requests/"+id+"/"+operation).session(session).with(csrf());
        if(key!=null) { call.param(key,value); }
        mvc.perform(call).andExpect(status().isFound()); reload();
    }

    // «Altro da definire» è offerta da OPT Beta (dichiarazione demo US-05), Centro PICUS e Operatore demo.
    UUID altro() { return catalog.activeMeasures().stream().filter(m -> m.name().equals("Altro da definire")).findFirst().orElseThrow().id(); }

    @ParameterizedTest(name="Esito finale: accettata={0}") @ValueSource(booleans={true,false})
    void optToBancoToOutcomeNotificationAndSeenWithTwoOrganizations(boolean accepted) throws Exception {
        var opt=login("operatore-opt");
        var beta=login("operatore-opt-2");
        mvc.perform(get("/opt/requests/new").session(opt)).andExpect(status().isOk());
        var submitted=mvc.perform(post("/opt/requests").session(opt).with(csrf())
                .param("measureId",altro().toString()).param("recipientType","SINGOLO")
                .param("note","Bisogno dimostrativo senza dati personali"))
            .andExpect(status().isFound()).andReturn();
        UUID id=UUID.fromString(submitted.getResponse().getRedirectedUrl().substring("/opt/requests/".length()));
        reload();
        mvc.perform(get("/opt/requests/"+id).session(beta)).andExpect(status().isNotFound());
        var banco=login("operatore-banco");
        mvc.perform(get("/banco/requests").session(banco)).andExpect(status().isOk())
            .andExpect(content().string(containsString("Inviate (in coda)")));
        banco(banco,id,"take-charge",null,null);
        banco(banco,id,"propose","providerId",A.toString());
        UUID first=requests.findByIdForBanco(id).orElseThrow().getPendingProposalId();
        banco(banco,id,"provider-refusal","proposalId",first.toString());
        mvc.perform(get("/opt/requests/"+id).session(opt)).andExpect(status().isOk())
            .andExpect(content().string(containsString("In lavorazione")));
        assertThat(notifications.findByOrganizationId(ALPHA)).isEmpty();
        banco(banco,id,"propose","providerId",B.toString());
        UUID second=requests.findByIdForBanco(id).orElseThrow().getPendingProposalId();
        if(accepted) {
            mvc.perform(post("/opt/proposals/"+id+"/"+second+"/accept").with(picus.requests.TestAppointments.params()).session(beta).with(csrf())).andExpect(status().is3xxRedirection());
            reload();
        }
        else { banco(banco,id,"reject","reason","Nessuna soluzione disponibile"); }
        mvc.perform(get("/opt/notifications").session(opt)).andExpect(status().isOk())
            .andExpect(model().attribute("unseenCount",1L))
            .andExpect(content().string(containsString(accepted?"Accettata":"Rifiutata")))
            .andExpect(content().string(not(containsString("Centro PICUS"))))
            .andExpect(content().string(not(containsString(first.toString()))));
        mvc.perform(get("/opt/notifications").session(beta)).andExpect(status().isOk())
            .andExpect(model().attribute("unseenCount",0L)).andExpect(content().string(not(containsString(id.toString()))));
        mvc.perform(post("/opt/notifications/"+id+"/seen").session(beta).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(post("/opt/notifications/"+id+"/seen").session(opt).with(csrf())).andExpect(status().isFound());
        reload();
        mvc.perform(get("/opt/notifications").session(opt)).andExpect(model().attribute("unseenCount",0L));
        assertThat(notifications.findByOrganizationId(ALPHA)).hasSize(1);
    }
}
