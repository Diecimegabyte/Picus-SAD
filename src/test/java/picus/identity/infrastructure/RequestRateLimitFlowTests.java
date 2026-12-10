package picus.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.scheduling.config.FixedDelayTask;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Limite generale di richieste per IP con risposta 429 (#157). Ogni test usa un IP diverso, così i conteggi di un
 * test non toccano gli altri.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "picus.rate-limit.enabled=true",
    "picus.rate-limit.max-requests=3",
    "picus.rate-limit.window=1m"
})
class RequestRateLimitFlowTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AdjustableClock clock;

    @Autowired
    private RequestRateLimiter limiter;

    @Autowired
    private ExpiredLimitsCleanup cleanup;

    @Autowired
    private ScheduledTaskHolder scheduledTasks;

    @TestConfiguration
    static class ClockConfiguration {
        @Bean
        @Primary
        AdjustableClock adjustableClock() {
            return new AdjustableClock(Instant.parse("2026-12-10T09:00:00Z"));
        }
    }

    @Test
    void overTheLimitTheAnswerIs429UntilTheWindowEnds() throws Exception {
        String ip = "203.0.113.21";
        for (int i = 0; i < 3; i++) {
            request("/login", ip).andExpect(status().isOk());
        }

        String body = request("/login", ip)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "60"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(body).isEqualTo(RequestRateLimitFilter.TOO_MANY_REQUESTS_MESSAGE);

        clock.advance(Duration.ofSeconds(45));
        request("/login", ip).andExpect(header().string("Retry-After", "15"));

        // Finita la finestra le richieste passano di nuovo.
        clock.advance(Duration.ofSeconds(15));
        request("/login", ip).andExpect(status().isOk());
    }

    @Test
    void theLimitAppliesBeforeAuthenticationAndPerAddress() throws Exception {
        String ip = "203.0.113.22";
        for (int i = 0; i < 3; i++) {
            request("/banco", ip).andExpect(status().is3xxRedirection());
        }

        // Anche chi non ha fatto l'accesso riceve 429: il filtro sta prima dell'autenticazione.
        request("/banco", ip).andExpect(status().isTooManyRequests());
        request("/login", "198.51.100.22").andExpect(status().isOk());
    }

    @Test
    void theLogRecordsOnlyTheEventAndTheCorrelationIdNotThePath() throws Exception {
        String ip = "203.0.113.24";
        // Percorso senza rotta che contiene un dato: non deve finire nel log.
        String path = "/RSSMRA80A01H501U/mario.rossi@example.org";
        Logger logger = (Logger) LoggerFactory.getLogger(RequestRateLimitFilter.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            for (int i = 0; i < 3; i++) {
                request(path, ip);
            }
            String correlationId = request(path, ip)
                    .andExpect(status().isTooManyRequests())
                    .andReturn().getResponse().getHeader("X-Correlation-Id");

            assertThat(appender.list).singleElement().satisfies(event -> {
                assertThat(event.getFormattedMessage())
                        .isEqualTo("Limite di richieste superato: risposta 429")
                        .doesNotContain("RSSMRA80A01H501U", "mario.rossi", ip);
                assertThat(event.getMDCPropertyMap()).containsEntry("correlationId", correlationId);
            });
        } finally {
            logger.detachAppender(appender);
        }
    }

    @Test
    void theCleanupIsScheduledWithAFixedDelayAndEmptiesTheCountersOfAddressesThatDoNotReturn() throws Exception {
        // Passaggi con fixedDelay di 60 secondi, come descritto in 13-protezione-dati.md: il successivo parte 60
        // secondi dopo la fine del precedente.
        assertThat(scheduledTasks.getScheduledTasks())
                .filteredOn(task -> task.toString().contains("ExpiredLimitsCleanup.removeExpired"))
                .singleElement()
                .satisfies(task -> assertThat(task.getTask()).isInstanceOfSatisfying(FixedDelayTask.class,
                        fixedDelay -> {
                            assertThat(fixedDelay.getIntervalDuration()).isEqualTo(Duration.ofMinutes(1));
                            assertThat(fixedDelay.getInitialDelayDuration()).isEqualTo(Duration.ofMinutes(1));
                        }));

        request("/login", "203.0.113.25").andExpect(status().isOk());
        assertThat(limiter.trackedAddresses()).isPositive();

        // Finite tutte le finestre, la pulizia (qui chiamata subito invece di attendere un minuto) svuota la mappa.
        clock.advance(Duration.ofHours(1));
        cleanup.removeExpired();
        assertThat(limiter.trackedAddresses()).isZero();
    }

    @Test
    void staticFilesAreNotCounted() throws Exception {
        String ip = "203.0.113.23";
        for (int i = 0; i < 10; i++) {
            request("/css/picus.css", ip).andExpect(status().isOk());
        }

        request("/login", ip).andExpect(status().isOk());
    }

    private ResultActions request(String path, String ip) throws Exception {
        return mvc.perform(get(path).with(request -> {
            request.setRemoteAddr(ip);
            return request;
        }));
    }
}
