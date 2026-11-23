package picus.providers.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.providers.domain.OfferedMeasureRepository;

/** Percorso reale OPT → persistenza → Banco, senza mock di identità o repository. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:us05-consultation")
@AutoConfigureMockMvc
@Transactional
class OfferedMeasureFlowTests {
    private static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID BETA = UUID.fromString("22222222-2222-2222-2222-222222222222");
    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired OfferedMeasureRepository offeredMeasures;
    @Autowired EntityManager em;

    MockHttpSession login(String username) throws Exception {
        return (MockHttpSession) mvc.perform(formLogin().user(username).password("picus-demo"))
            .andExpect(status().isFound()).andReturn().getRequest().getSession();
    }

    void reload() { em.flush(); em.clear(); }

    @Test
    void bancoSeesBothOptUpdatesButCannotModifyTheirDeclarations() throws Exception {
        var alpha = login("operatore-opt");
        var beta = login("operatore-opt-2");
        var banco = login("operatore-banco");
        var measure = catalog.activeMeasures().getFirst();
        mvc.perform(get("/opt").session(alpha)).andExpect(content().string(containsString("/opt/measures")));
        mvc.perform(get("/banco").session(banco)).andExpect(content().string(containsString("/banco/offered-measures")));

        mvc.perform(post("/opt/measures").session(alpha).with(csrf())
                .param("measureId", measure.id().toString()).param("organizationId", BETA.toString())
                .param("slotRows[0].day", "FRIDAY").param("slotRows[0].start", "14:00").param("slotRows[0].end", "18:00")
                .param("slotRows[1].day", "MONDAY").param("slotRows[1].start", "08:00").param("slotRows[1].end", "13:00"))
            .andExpect(redirectedUrl("/opt/measures"));
        mvc.perform(post("/opt/measures").session(beta).with(csrf())
                .param("measureId", measure.id().toString())
                .param("slotRows[0].day", "TUESDAY").param("slotRows[0].start", "14:00").param("slotRows[0].end", "18:00"))
            .andExpect(redirectedUrl("/opt/measures"));
        reload();
        assertThat(offeredMeasures.findByOrganizationId(ALPHA)).hasSize(1);
        assertThat(offeredMeasures.findByOrganizationId(BETA)).hasSize(1);

        // OPT Alpha è a Napoli (063049), OPT Beta a Pozzuoli (063060): ogni comune mostra solo le sue OPT.
        mvc.perform(get("/banco/offered-measures").session(banco).param("comune", "063049"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("OPT Alpha")))
            .andExpect(content().string(not(containsString("OPT Beta"))))
            .andExpect(content().string(containsString(measure.name())))
            .andExpect(content().string(containsString("Lunedì 08:00–13:00")))
            .andExpect(content().string(containsString("Venerdì 14:00–18:00")));
        mvc.perform(get("/banco/offered-measures").session(banco).param("comune", "063060"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("OPT Beta")))
            .andExpect(content().string(containsString("Martedì 14:00–18:00")));
        mvc.perform(get("/banco/offered-measures").session(banco))
            .andExpect(status().isOk())
            .andExpect(content().string(not(containsString("Modifica"))))
            .andExpect(content().string(not(containsString("Rimuovi"))));
        mvc.perform(get("/opt/measures").session(alpha))
            .andExpect(content().string(containsString("Lunedì")))
            .andExpect(content().string(not(containsString("Martedì"))));
        mvc.perform(get("/opt/measures").session(beta))
            .andExpect(content().string(containsString("Martedì")))
            .andExpect(content().string(not(containsString("Lunedì"))));

        mvc.perform(post("/opt/measures").session(alpha).with(csrf())
                .param("measureId", measure.id().toString())
                .param("slotRows[0].day", "WEDNESDAY").param("slotRows[0].start", "08:00").param("slotRows[0].end", "13:00")
                .param("slotRows[1].day", "WEDNESDAY").param("slotRows[1].start", "12:00").param("slotRows[1].end", "13:00"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("sovrapposte")));
        mvc.perform(post("/opt/measures").session(alpha).with(csrf())
                .param("measureId", measure.id().toString())
                .param("slotRows[0].day", "WEDNESDAY").param("slotRows[0].start", "08:00").param("slotRows[0].end", "13:00"))
            .andExpect(redirectedUrl("/opt/measures"));
        reload();
        mvc.perform(get("/banco/offered-measures").session(banco).param("comune", "063049"))
            .andExpect(content().string(containsString("Mercoledì 08:00–13:00")))
            .andExpect(content().string(not(containsString("Lunedì"))));
        mvc.perform(get("/banco/offered-measures").session(banco).param("comune", "063060"))
            .andExpect(content().string(containsString("Martedì 14:00–18:00")));
        mvc.perform(post("/banco/offered-measures").session(banco).with(csrf()))
            .andExpect(status().isMethodNotAllowed());
        mvc.perform(post("/opt/measures").session(banco).with(csrf())
                .param("measureId", measure.id().toString())
                .param("slotRows[0].day", "SUNDAY").param("slotRows[0].start", "08:00").param("slotRows[0].end", "13:00"))
            .andExpect(status().isForbidden());
        reload();
        assertThat(offeredMeasures.findByOrganizationIdAndMeasureId(ALPHA, measure.id()).orElseThrow()
            .getAvailabilitySlots()).singleElement().satisfies(slot ->
                assertThat(slot.getDayOfWeek()).isEqualTo(java.time.DayOfWeek.WEDNESDAY));

        mvc.perform(post("/opt/measures/" + measure.id() + "/delete").session(alpha).with(csrf()))
            .andExpect(redirectedUrl("/opt/measures"));
        reload();
        mvc.perform(get("/banco/offered-measures").session(banco).param("comune", "063049"))
            .andExpect(content().string(not(containsString("OPT Alpha"))))
            .andExpect(content().string(containsString("Nessuna OPT con offerta in questo comune.")))
            // Pozzuoli confina con Napoli: il comune vuoto suggerisce dove trovare offerta.
            .andExpect(content().string(containsString("Nei comuni confinanti:")));
        mvc.perform(get("/banco/offered-measures").session(banco).param("comune", "063060"))
            .andExpect(content().string(containsString("OPT Beta")));
        assertThat(offeredMeasures.findByOrganizationId(ALPHA)).isEmpty();
        assertThat(offeredMeasures.findByOrganizationId(BETA)).hasSize(1);
    }

    @ParameterizedTest
    @CsvSource({"operatore-banco,200", "operatore-opt,403", "operatore-opt-2,403",
        "amministratore-account,403", "operatore-pagato-dal-banco,403"})
    void consultationRequiresBancoWithRealSeedAuthorities(String username, int expected) throws Exception {
        mvc.perform(get("/banco/offered-measures").session(login(username)))
            .andExpect(status().is(expected));
    }

    @Test
    void emptyConsultationAndAnonymousAccess() throws Exception {
        mvc.perform(get("/banco/offered-measures").session(login("operatore-banco")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Nessuna misura dichiarata dalle OPT")));
        mvc.perform(get("/banco/offered-measures"))
            .andExpect(status().isFound()).andExpect(redirectedUrlPattern("**/login"));
    }
}
