package picus.providers.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;

/** CSV dell'offerta delle OPT con i filtri della pagina (US-33). */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:us33-offerta")
@AutoConfigureMockMvc
@Transactional
class OfferedMeasureCsvFlowTests {
    static final String HEADER = "﻿OPT;Comune;Provincia;Misura;Fasce settimanali\r\n";
    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    MockHttpSession banco;
    MeasureView first;
    MeasureView second;

    MockHttpSession login(String username) throws Exception {
        return (MockHttpSession) mvc.perform(formLogin().user(username).password("picus-demo"))
            .andExpect(status().isFound()).andReturn().getRequest().getSession();
    }

    /** OPT Alpha (Napoli) dichiara la prima misura in due fasce, OPT Beta (Pozzuoli) la seconda. */
    @BeforeEach
    void declare() throws Exception {
        banco = login("operatore-banco");
        first = catalog.activeMeasures().get(0);
        second = catalog.activeMeasures().get(1);
        mvc.perform(post("/opt/measures").session(login("operatore-opt")).with(csrf())
                .param("measureId", first.id().toString())
                .param("slotRows[0].day", "MONDAY").param("slotRows[0].start", "08:00").param("slotRows[0].end", "13:00")
                .param("slotRows[1].day", "FRIDAY").param("slotRows[1].start", "14:00").param("slotRows[1].end", "18:00"))
            .andExpect(redirectedUrl("/opt/measures"));
        mvc.perform(post("/opt/measures").session(login("operatore-opt-2")).with(csrf())
                .param("measureId", second.id().toString())
                .param("slotRows[0].day", "TUESDAY").param("slotRows[0].start", "14:00").param("slotRows[0].end", "18:00"))
            .andExpect(redirectedUrl("/opt/measures"));
    }

    String csv(String... params) throws Exception {
        var request = get("/banco/offered-measures/export.csv").session(banco);
        for (int i = 0; i < params.length; i += 2) {
            request = request.param(params[i], params[i + 1]);
        }
        return new String(mvc.perform(request)
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
            .andReturn().getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
    }

    @Test
    void withoutFiltersEveryDeclarationOfTheRegionIsARow() throws Exception {
        String out = csv();
        assertThat(out).startsWith(HEADER);
        assertThat(out).contains("OPT Alpha;Napoli;Napoli;" + first.name() + ";Lunedì 08:00–13:00, Venerdì 14:00–18:00\r\n");
        assertThat(out).contains("OPT Beta;Pozzuoli;Napoli;" + second.name() + ";Martedì 14:00–18:00\r\n");
        assertThat(out.split("\r\n")).hasSize(3);
    }

    @Test
    void theMunicipalityAndTheMeasureOfThePageRestrictTheRows() throws Exception {
        String napoli = csv("comune", "063049");
        assertThat(napoli).contains("OPT Alpha").doesNotContain("OPT Beta");

        String perMisura = csv("misura", second.id().toString());
        assertThat(perMisura).contains("OPT Beta").doesNotContain("OPT Alpha");

        assertThat(csv("comune", "063049", "misura", second.id().toString())).isEqualTo(HEADER);
        assertThat(csv("provincia", "063")).contains("OPT Alpha").contains("OPT Beta");
        assertThat(csv("provincia", "065")).isEqualTo(HEADER);
        mvc.perform(get("/banco/offered-measures/export.csv").session(banco).param("comune", "063049"))
            .andExpect(header().string("Content-Disposition", containsString("picus-offerta-napoli.csv")));
    }

    @Test
    void thePageLinksTheDownloadWithItsFilters() throws Exception {
        mvc.perform(get("/banco/offered-measures").session(banco).param("comune", "063049"))
            .andExpect(content().string(containsString("/banco/offered-measures/export.csv?")))
            .andExpect(content().string(containsString("comune=063049")))
            .andExpect(content().string(containsString("Scarica CSV")));
    }

    @Test
    void optCannotDownload() throws Exception {
        mvc.perform(get("/banco/offered-measures/export.csv").session(login("operatore-opt")))
            .andExpect(status().isForbidden());
    }
}
