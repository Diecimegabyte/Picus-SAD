package picus.requests.web;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.requests.domain.*;

/**
 * US-37: l'OPT richiedente vede l'appuntamento nel dettaglio della propria richiesta, «da fissare a cura del Banco»
 * finché il Banco non lo fissa, e la notifica dell'accettazione glielo dice. Le altre OPT ricevono 404.
 */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:opt-appointment-detail", "picus.demo.offered-measures=true",
    "picus.demo.requests=false"})
@AutoConfigureMockMvc
@Transactional
class OptAppointmentDetailFlowTests {
    static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID OPT_BETA_PROVIDER = UUID.fromString("55555555-5555-5555-5555-555555555555");
    static final ZoneId ROME = ZoneId.of("Europe/Rome");
    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired ServiceRequestRepository requests;
    @Autowired EntityManager entityManager;
    UUID requestId;

    static RequestPostProcessor alpha() { return user("operatore-opt").roles("OPERATORE_OPT"); }
    static RequestPostProcessor beta() { return user("operatore-opt-2").roles("OPERATORE_OPT"); }
    static RequestPostProcessor banco() { return user("operatore-banco").roles("OPERATORE_BANCO"); }

    /** Richiesta di OPT Alpha proposta a OPT Beta, che accetta senza appuntamento. */
    @BeforeEach void acceptedRequest() throws Exception {
        UUID altro = catalog.activeMeasures().stream().filter(m -> m.name().equals("Altro da definire")).findFirst().orElseThrow().id();
        var request = new ServiceRequest(ALPHA, altro, RecipientType.NUCLEO, "Nota della pratica");
        request.takeCharge();
        requestId = requests.save(request).getId();
        flushAndClear();
        mvc.perform(post("/banco/requests/" + requestId + "/propose").with(banco()).with(csrf())
            .param("providerId", OPT_BETA_PROVIDER.toString())).andExpect(status().isFound());
        flushAndClear();
        UUID proposal = requests.findByIdForBanco(requestId).orElseThrow().getPendingProposalId();
        mvc.perform(post("/opt/proposals/" + requestId + "/" + proposal + "/accept").with(beta()).with(csrf()))
            .andExpect(status().isFound());
        flushAndClear();
    }

    void flushAndClear() { entityManager.flush(); entityManager.clear(); }

    String detail() { return "/opt/requests/" + requestId; }

    @Test void withoutAppointmentTheDetailSaysTheBancoWillScheduleIt() throws Exception {
        mvc.perform(get(detail()).with(alpha()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Appuntamento da fissare a cura del Banco")))
            .andExpect(content().string(not(containsString("/appointment\""))));
        mvc.perform(get("/opt/notifications").with(alpha()))
            .andExpect(content().string(containsString("appuntamento lo fissa il Banco: data e ora arrivano con una notifica a parte")));
    }

    @Test void remoteAppointmentShowsDateModeAndLinkInANewTab() throws Exception {
        String day = LocalDate.now(ROME).plusDays(5).toString();
        mvc.perform(post("/banco/requests/" + requestId + "/appointment").with(banco()).with(csrf())
                .param("date", day).param("time", "15:45").param("mode", "A_DISTANZA")
                .param("videoLink", "https://meet.example.org/picus"))
            .andExpect(status().isFound());
        flushAndClear();
        mvc.perform(get(detail()).with(alpha()))
            .andExpect(content().string(not(containsString("Appuntamento da fissare"))))
            .andExpect(content().string(containsString("15:45")))
            .andExpect(content().string(containsString("A distanza")))
            .andExpect(content().string(containsString(
                "href=\"https://meet.example.org/picus\" target=\"_blank\" rel=\"noopener noreferrer\"")))
            .andExpect(content().string(containsString("Apri la videochiamata (https://meet.example.org/picus)")))
            .andExpect(content().string(containsString("(si apre in una nuova scheda)")));
        // La notifica del Banco porta al dettaglio della richiesta.
        mvc.perform(get("/opt/notifications").with(alpha()))
            .andExpect(content().string(containsString("href=\"" + detail() + "\"")));
    }

    @Test void inPersonAppointmentShowsPlaceAndContact() throws Exception {
        String day = LocalDate.now(ROME).plusDays(3).toString();
        mvc.perform(post("/banco/requests/" + requestId + "/appointment").with(banco()).with(csrf())
                .param("date", day).param("time", "10:30").param("mode", "IN_PRESENZA")
                .param("place", "Sede OPT Beta, primo piano").param("contactPerson", "Sportello accoglienza, 081 000000"))
            .andExpect(status().isFound());
        flushAndClear();
        mvc.perform(get(detail()).with(alpha()))
            .andExpect(content().string(containsString("Sede OPT Beta, primo piano")))
            .andExpect(content().string(containsString("Sportello accoglienza, 081 000000")))
            .andExpect(content().string(not(containsString("videochiamata"))));
    }

    @Test void anotherOptGetsNotFound() throws Exception {
        mvc.perform(get(detail()).with(beta())).andExpect(status().isNotFound());
    }
}
