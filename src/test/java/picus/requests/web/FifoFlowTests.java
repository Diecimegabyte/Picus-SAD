package picus.requests.web;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.requests.domain.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:fifo-http")
@AutoConfigureMockMvc
@Transactional
class FifoFlowTests {
    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired EntityManager em;
    @Autowired ServiceRequestRepository repository;

    UUID queued(Instant created) {
        var request = new ServiceRequest(UUID.fromString("11111111-1111-1111-1111-111111111111"),
            catalog.activeMeasures().get(0).id(), RecipientType.SINGOLO, "Richiesta FIFO fittizia");
        em.persist(request); em.flush();
        UUID id = request.getId();
        em.createNativeQuery("update service_requests set created_at = :date where id = :id")
            .setParameter("date", created).setParameter("id", id).executeUpdate();
        em.clear(); return id;
    }

    @Test void aDirectPostCannotSkipAnOlderRequest() throws Exception {
        UUID first = queued(Instant.parse("2026-01-01T12:00:00Z"));
        UUID later = queued(Instant.parse("2026-01-01T12:01:00Z"));
        mvc.perform(post("/banco/requests/" + later + "/take-charge")
            .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf()))
            .andExpect(redirectedUrl("/banco/requests"))
            .andExpect(flash().attribute("error", "Prendere in carico la prima richiesta Inviata della coda."));
        assertThat(repository.findByIdForBanco(first).orElseThrow().getStatus()).isEqualTo(RequestStatus.INVIATA);
        assertThat(repository.findByIdForBanco(later).orElseThrow().getStatus()).isEqualTo(RequestStatus.INVIATA);
    }

    @Test void afterTheOldestIsTakenTheSecondCanBeTaken() throws Exception {
        UUID first = queued(Instant.parse("2026-01-01T12:00:00Z"));
        UUID later = queued(Instant.parse("2026-01-01T12:01:00Z"));
        for (UUID id : new UUID[]{first, later}) {
            mvc.perform(post("/banco/requests/" + id + "/take-charge")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf()))
                .andExpect(status().isFound());
        }
        assertThat(repository.findByIdForBanco(later).orElseThrow().getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
    }
}
