package picus.shell.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import ch.qos.logback.core.rolling.RollingFileAppender;
import ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy;
import jakarta.servlet.FilterChain;
import jakarta.servlet.RequestDispatcher;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import picus.identity.application.AccountAdministrationService;
import picus.identity.application.NewOperatorAccount;
import picus.identity.domain.DemoMailbox;
import picus.identity.domain.OperatorType;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class LoggingAndErrorHandlingTests {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    CorrelationIdFilter correlationIdFilter;

    @Autowired
    ErrorCorrelationAdvice errorCorrelationAdvice;

    @Autowired
    AccountAdministrationService accountAdministrationService;

    @Autowired
    DemoMailbox demoMailbox;

    @Test
    void generatesDistinctServerCorrelationIdsPerRequestAndIgnoresIncomingHeaderAsPrimaryId() throws Exception {
        MvcResult first = mockMvc.perform(get("/error").accept(MediaType.TEXT_HTML)
                        .header(CorrelationIdFilter.HEADER_NAME, "client-shared-id-123")
                        .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 500))
                .andExpect(status().isInternalServerError())
                .andExpect(header().string(CorrelationIdFilter.HEADER_NAME,
                        matchesPattern("^[0-9a-fA-F-]{36}$")))
                .andExpect(content().string(containsString("Codice di riferimento da comunicare al Banco:")))
                .andReturn();

        MvcResult second = mockMvc.perform(get("/error").accept(MediaType.TEXT_HTML)
                        .header(CorrelationIdFilter.HEADER_NAME, "client-shared-id-123")
                        .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 500))
                .andExpect(status().isInternalServerError())
                .andReturn();

        String firstCid = first.getResponse().getHeader(CorrelationIdFilter.HEADER_NAME);
        String secondCid = second.getResponse().getHeader(CorrelationIdFilter.HEADER_NAME);
        assertThat(firstCid)
                .isNotEqualTo("client-shared-id-123")
                .isNotEqualTo(secondCid);
    }

    @Test
    void filterLogsStackTraceWithServerCorrelationIdStoresValidClientIdSeparatelyAndClearsMdc() {
        Logger logger = (Logger) LoggerFactory.getLogger(CorrelationIdFilter.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/banco/test-guasto");
            request.addHeader(CorrelationIdFilter.HEADER_NAME, "client-req-12345");
            MockHttpServletResponse response = new MockHttpServletResponse();
            AtomicReference<String> seenServerCid = new AtomicReference<>();
            AtomicReference<String> seenClientCid = new AtomicReference<>();

            FilterChain failingChain = (req, res) -> {
                seenServerCid.set(MDC.get(CorrelationIdFilter.MDC_KEY));
                seenClientCid.set(MDC.get(CorrelationIdFilter.CLIENT_MDC_KEY));
                throw new IllegalStateException("Dettaglio tecnico sensibile");
            };

            assertThatThrownBy(() -> correlationIdFilter.doFilter(request, response, failingChain))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Dettaglio tecnico sensibile");

            assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isNull();
            assertThat(MDC.get(CorrelationIdFilter.CLIENT_MDC_KEY)).isNull();
            String generatedCid = response.getHeader(CorrelationIdFilter.HEADER_NAME);
            assertThat(generatedCid).matches("^[0-9a-fA-F-]{36}$");
            assertThat(seenServerCid.get()).isEqualTo(generatedCid);
            assertThat(seenClientCid.get()).isEqualTo("client-req-12345");
            assertThat(CorrelationIdFilter.sanitizeClientCorrelationId("bad\nheader")).isEmpty();

            assertThat(appender.list).anySatisfy(event -> {
                assertThat(event.getFormattedMessage())
                        .contains(generatedCid, "/banco/test-guasto")
                        .doesNotContain("client-req-12345");
                assertThat(event.getThrowableProxy()).isNotNull();
                assertThat(event.getThrowableProxy().getMessage()).contains("Dettaglio tecnico sensibile");
            });
        } finally {
            logger.detachAppender(appender);
            MDC.clear();
        }
    }

    @Test
    void errorCorrelationAdviceReadsMdcOrFallsBackToRequestAttribute() {
        MDC.clear();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(CorrelationIdFilter.REQUEST_ATTRIBUTE, "cid-attr-1234");
        assertThat(errorCorrelationAdvice.correlationId(request)).isEqualTo("cid-attr-1234");

        MDC.put(CorrelationIdFilter.MDC_KEY, "cid-mdc-5678");
        try {
            assertThat(errorCorrelationAdvice.correlationId(request)).isEqualTo("cid-mdc-5678");
        } finally {
            MDC.clear();
        }
    }

    @Test
    @WithMockUser(username = "amministratore-account", roles = "AMMINISTRATORE_ACCOUNT")
    void accountAdministrationLogsAuditReferencesWithoutUsernamesOrEmails() {
        Logger rootLogger = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        rootLogger.addAppender(appender);

        try {
            String suffix = UUID.randomUUID().toString().substring(0, 8);
            String createdUsername = "operatore-audit-" + suffix;
            String createdEmail = createdUsername + "@picus.example";

            UUID accountId = accountAdministrationService.createOperatorAccount(
                    new NewOperatorAccount(createdUsername, createdEmail, "PasswordSicura123!",
                            OperatorType.INTERNO, "Operatore Prova", "3331234567"));
            accountAdministrationService.updateOperatorAccount(
                    accountId, "aggiornato-" + createdEmail, OperatorType.INTERNO, "Operatore Prova", "3331234567");
            accountAdministrationService.revoke(accountId);

            assertThat(appender.list).anySatisfy(event ->
                    assertThat(event.getFormattedMessage()).contains(accountId.toString()));
            assertThat(appender.list).noneSatisfy(event ->
                    assertThat(event.getFormattedMessage())
                            .containsAnyOf("amministratore-account", createdUsername, createdEmail));
        } finally {
            rootLogger.detachAppender(appender);
        }
    }

    @Test
    void accessDeniedLogsOpaqueReferenceWithoutUsername() throws Exception {
        Logger rootLogger = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        rootLogger.addAppender(appender);

        try {
            mockMvc.perform(get("/admin").with(user("operatore-opt").roles("OPERATORE_OPT")))
                    .andExpect(status().isForbidden());

            assertThat(appender.list).anySatisfy(event ->
                    assertThat(event.getFormattedMessage()).contains("Accesso negato a GET /admin"));
            assertThat(appender.list).noneSatisfy(event ->
                    assertThat(event.getFormattedMessage()).contains("operatore-opt"));
        } finally {
            rootLogger.detachAppender(appender);
        }
    }

    @Test
    void passwordResetDeliversEmailToDemoSmtpExposesLinkOnAdminDemoMailboxAndLogsNoPii() throws Exception {
        demoMailbox.clear();
        Logger rootLogger = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        rootLogger.addAppender(appender);

        try {
            mockMvc.perform(post("/password-reset/request")
                            .param("email", "operatore-opt@picus.example")
                            .with(csrf()))
                    .andExpect(status().isOk());
            // L'email parte dopo il commit, su un altro thread (#229).
            long deadline = System.currentTimeMillis() + 5000;
            while (demoMailbox.recentMessages().isEmpty() && System.currentTimeMillis() < deadline) {
                Thread.sleep(20);
            }

            mockMvc.perform(get("/demo/mail").with(user("operatore-opt").roles("OPERATORE_OPT")))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get("/demo/mail").with(user("amministratore-account").roles("AMMINISTRATORE_ACCOUNT")))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("operatore-opt@picus.example")))
                    .andExpect(content().string(containsString("/password-reset?token=")));

            List<DemoMailbox.ReceivedEmail> received = demoMailbox.drainMessages();
            assertThat(received).hasSize(1);
            assertThat(received.getFirst().resetLink()).contains("/password-reset?token=");

            mockMvc.perform(post("/demo/mail/clear")
                            .with(user("amministratore-account").roles("AMMINISTRATORE_ACCOUNT"))
                            .with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/demo/mail"));

            assertThat(appender.list).noneSatisfy(event ->
                    assertThat(event.getFormattedMessage())
                            .containsAnyOf("operatore-opt@picus.example", "token="));
        } finally {
            rootLogger.detachAppender(appender);
        }
    }

    @Test
    void communicationArrivesInDemoMailboxAndRecipientCanOpenIt() throws Exception {
        UUID communicationId = UUID.randomUUID();
        String path = "/communications/" + communicationId;
        demoMailbox.clear();
        try {
            mockMvc.perform(post("/banco/communications")
                            .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf())
                            .param("communicationId", communicationId.toString())
                            .param("audience", "TUTTE_LE_OPT")
                            .param("excludedIds", "22222222-2222-2222-2222-222222222222")
                            .param("category", "INSTITUTIONAL")
                            .param("title", "Incontro di dicembre")
                            .param("content", "Testo disponibile solo in PICUS"))
                    .andExpect(status().isFound());

            await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                    mockMvc.perform(get("/demo/mail")
                                    .with(user("amministratore-account").roles("AMMINISTRATORE_ACCOUNT")))
                            .andExpect(status().isOk())
                            .andExpect(content().string(containsString("operatore-opt@picus.example")))
                            .andExpect(content().string(containsString("Incontro di dicembre")))
                            .andExpect(content().string(containsString("http://localhost:8081" + path))));

            assertThat(demoMailbox.recentMessages()).singleElement().satisfies(email -> {
                assertThat(email.recipients()).containsExactly("operatore-opt@picus.example");
                assertThat(email.rawContent()).doesNotContain("Testo disponibile solo in PICUS");
            });
            mockMvc.perform(get(path).with(user("operatore-opt").roles("OPERATORE_OPT")))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Testo disponibile solo in PICUS")));
        } finally {
            demoMailbox.clear();
        }
    }

    @Test
    void rollingFileAppenderUsesPicusLoggingPropertiesFromYaml() {
        LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
        assertThat(context.getProperty("LOG_PATH")).isEqualTo("logs");
        assertThat(context.getProperty("LOG_FILE_NAME")).isEqualTo("picus");
        assertThat(context.getProperty("LOG_MAX_FILE_SIZE")).isEqualTo("10MB");
        assertThat(context.getProperty("LOG_MAX_HISTORY")).isEqualTo("30");
        assertThat(context.getProperty("LOG_TOTAL_SIZE_CAP")).isEqualTo("500MB");

        Logger rootLogger = context.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        var appender = rootLogger.getAppender("ROLLING_FILE");
        assertThat(appender).isInstanceOf(RollingFileAppender.class);
        RollingFileAppender<?> rollingAppender = (RollingFileAppender<?>) appender;
        assertThat(rollingAppender.getRollingPolicy()).isInstanceOf(SizeAndTimeBasedRollingPolicy.class);
    }
}
