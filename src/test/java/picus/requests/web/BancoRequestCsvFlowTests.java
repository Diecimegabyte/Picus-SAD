package picus.requests.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.requests.application.RequestReference;
import picus.requests.domain.RecipientType;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

/** CSV della coda e delle richieste chiuse del Banco (US-33). */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:banco-csv")
@AutoConfigureMockMvc
@Transactional
class BancoRequestCsvFlowTests {
    static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final Pattern UUID_TEXT = Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    static final String HEADER = "﻿Numero;Misura;Destinatario;Arrivata il;Stato;Posizione in coda;Giorni di attesa";
    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired EntityManager em;
    @Autowired ServiceRequestRepository repository;

    RequestPostProcessor banco() {
        return user("operatore-banco").roles("OPERATORE_BANCO");
    }

    UUID queued(Instant created) {
        var request = new ServiceRequest(ALPHA, catalog.activeMeasures().get(0).id(), RecipientType.SINGOLO, "Nota riservata di prova");
        em.persist(request); em.flush();
        UUID id = request.getId();
        em.createNativeQuery("update service_requests set created_at = :date where id = :id")
            .setParameter("date", created).setParameter("id", id).executeUpdate();
        em.clear(); return id;
    }

    void rejected(UUID id) {
        var request = em.find(ServiceRequest.class, id);
        request.takeCharge(); request.reject("Chiusura fittizia");
        em.flush(); em.clear();
    }

    String reference(UUID id) {
        return RequestReference.format(repository.findByIdForBanco(id).orElseThrow().getNumber());
    }

    String csv(String path, String... params) throws Exception {
        var request = get(path).with(banco());
        for (int i = 0; i < params.length; i += 2) {
            request = request.param(params[i], params[i + 1]);
        }
        byte[] body = mvc.perform(request)
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
            .andExpect(header().string("X-Content-Type-Options", "nosniff"))
            .andReturn().getResponse().getContentAsByteArray();
        return new String(body, StandardCharsets.UTF_8);
    }

    @Test void queueCsvHasTheRowsOfThePageInTheSameOrderAndNoAssistedData() throws Exception {
        UUID taken = queued(Instant.parse("2025-12-31T10:00:00Z"));
        UUID first = queued(Instant.parse("2026-01-01T12:00:00Z"));
        UUID second = queued(Instant.parse("2026-01-01T12:01:00Z"));
        UUID closed = queued(Instant.parse("2025-06-01T08:00:00Z"));
        rejected(closed);
        mvc.perform(post("/banco/requests/" + taken + "/take-charge").with(banco()).with(csrf()))
            .andExpect(status().isFound());

        mvc.perform(get("/banco/requests/export.csv").with(banco()))
            .andExpect(header().string("Content-Disposition", containsString("attachment; filename=\"picus-richieste.csv\"")));
        String out = csv("/banco/requests/export.csv");

        List<String> lines = Arrays.asList(out.split("\r\n"));
        assertThat(lines.get(0)).isEqualTo(HEADER);
        // Inviate per posizione in coda, poi In lavorazione, poi le chiuse: l'ordine delle sezioni della pagina.
        assertThat(lines.subList(1, lines.size())).extracting(l -> l.substring(0, l.indexOf(';')))
            .containsExactly(reference(first), reference(second), reference(taken), reference(closed));
        assertThat(lines.get(1)).contains(";Inviata;1;");
        assertThat(lines.get(2)).contains(";Inviata;2;");
        assertThat(lines.get(3)).contains(";In lavorazione;;");
        assertThat(lines.get(4)).endsWith(";Rifiutata;;");
        assertThat(out).doesNotContain("Nota riservata").doesNotContain("Chiusura fittizia");
        assertThat(UUID_TEXT.matcher(out).find()).isFalse();
    }

    @Test void closedCsvFollowsTheChosenOutcomeAndContainsEveryPage() throws Exception {
        Instant start = Instant.parse("2020-01-01T00:00:00Z");
        // Una più delle 50 righe di una pagina: il CSV le contiene tutte.
        for (int i = 0; i <= 50; i++) {
            rejected(queued(start.plusSeconds(i)));
        }
        queued(Instant.parse("2026-01-01T12:00:00Z"));

        String rifiutate = csv("/banco/requests/closed/export.csv", "esito", "rifiutate");
        assertThat(rifiutate.split("\r\n")).hasSize(52);
        assertThat(rifiutate).doesNotContain(";Inviata;");

        String accettate = csv("/banco/requests/closed/export.csv", "esito", "accettate");
        assertThat(accettate).isEqualTo(HEADER + "\r\n");

        mvc.perform(get("/banco/requests/closed/export.csv").param("esito", "accettate").with(banco()))
            .andExpect(header().string("Content-Disposition", containsString("picus-richieste-accettate.csv")));
    }

    @Test void listPagesOfferTheDownloadWithTheirFilter() throws Exception {
        mvc.perform(get("/banco/requests").with(banco()))
            .andExpect(content().string(containsString("href=\"/banco/requests/export.csv\" download")))
            .andExpect(content().string(containsString("Scarica CSV")));
        mvc.perform(get("/banco/requests/closed").param("esito", "accettate").with(banco()))
            .andExpect(content().string(containsString("href=\"/banco/requests/closed/export.csv?esito=accettate\" download")));
    }

    @Test void otherRolesCannotDownload() throws Exception {
        mvc.perform(get("/banco/requests/export.csv").with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(status().isForbidden());
        mvc.perform(get("/banco/requests/closed/export.csv").with(user("operatore-pagato-dal-banco").roles("OPERATORE_PAGATO_DAL_BANCO")))
            .andExpect(status().isForbidden());
    }
}
