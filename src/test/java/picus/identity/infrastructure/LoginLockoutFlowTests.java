package picus.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Blocco dopo troppi accessi falliti per coppia username e IP, nella catena di Spring Security (#157). Ogni test usa
 * un IP diverso, così i blocchi di un test non toccano gli altri.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "picus.security.login-attempts.max-failures=3",
    "picus.security.login-attempts.window=15m",
    "picus.security.login-attempts.lock-duration=15m"
})
class LoginLockoutFlowTests {

    private static final String USER = "operatore-banco";
    private static final String PASSWORD = "picus-demo";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AdjustableClock clock;

    @TestConfiguration
    static class ClockConfiguration {
        @Bean
        @Primary
        AdjustableClock adjustableClock() {
            return new AdjustableClock(Instant.parse("2026-12-10T09:00:00Z"));
        }
    }

    @Test
    void afterTooManyFailuresEvenTheRightPasswordIsRejectedUntilTheLockEnds() throws Exception {
        String ip = "203.0.113.1";
        for (int i = 0; i < 3; i++) {
            login(USER, "sbagliata", ip).andExpect(redirectedUrl("/login?error"));
        }

        // Bloccato: la password giusta non entra e la pagina spiega il motivo.
        login(USER, PASSWORD, ip).andExpect(redirectedUrl("/login?blocked"));
        String page = mvc.perform(get("/login?blocked"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(page).contains("id=\"login-blocked\"", "Troppi tentativi non riusciti");

        // Finito il blocco si entra di nuovo.
        clock.advance(Duration.ofMinutes(15));
        login(USER, PASSWORD, ip).andExpect(redirectedUrl("/banco"));
    }

    @Test
    void theBlockConcernsOnlyThatUsernameFromThatAddress() throws Exception {
        String ip = "203.0.113.2";
        for (int i = 0; i < 3; i++) {
            login(USER, "sbagliata", ip);
        }

        // Stesso utente da un altro IP, e un altro utente dallo stesso IP (colleghi della stessa sede): entrano.
        login(USER, PASSWORD, "198.51.100.2").andExpect(redirectedUrl("/banco"));
        login("operatore-opt", PASSWORD, ip).andExpect(redirectedUrl("/opt"));
    }

    @Test
    void aSuccessfulLoginClearsThePreviousFailures() throws Exception {
        String ip = "203.0.113.3";
        login(USER, "sbagliata", ip);
        login(USER, "sbagliata", ip);
        login(USER, PASSWORD, ip).andExpect(redirectedUrl("/banco"));

        login(USER, "sbagliata", ip);
        login(USER, "sbagliata", ip);
        login(USER, PASSWORD, ip).andExpect(redirectedUrl("/banco"));
    }

    @Test
    void unknownUsernamesAreCountedLikeExistingOnes() throws Exception {
        String ip = "203.0.113.4";
        for (int i = 0; i < 3; i++) {
            login("non-esiste", "sbagliata", ip).andExpect(redirectedUrl("/login?error"));
        }

        // Stessa risposta di un account esistente: il blocco non rivela quali username esistono.
        login("non-esiste", "sbagliata", ip).andExpect(redirectedUrl("/login?blocked"));
    }

    private ResultActions login(String username, String password, String ip) throws Exception {
        return mvc.perform(post("/login")
                .with(csrf())
                .with(request -> {
                    request.setRemoteAddr(ip);
                    return request;
                })
                .param("username", username)
                .param("password", password));
    }
}
