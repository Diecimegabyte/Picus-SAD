package picus.shell.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import ch.qos.logback.core.rolling.RollingFileAppender;
import ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy;
import jakarta.servlet.FilterChain;
import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import picus.identity.domain.ResetLinkSender;

@SpringBootTest
@AutoConfigureMockMvc
class LoggingAndErrorHandlingTests {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    CorrelationIdFilter correlationIdFilter;

    @Autowired
    ErrorCorrelationAdvice errorCorrelationAdvice;

    @Autowired
    ResetLinkSender resetLinkSender;

    @Test
    void generatesAndPropagatesCorrelationIdHeaderAndDisplaysItOnErrorPage() throws Exception {
        mockMvc.perform(get("/error").accept(MediaType.TEXT_HTML)
                        .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 500))
                .andExpect(status().isInternalServerError())
                .andExpect(header().string(CorrelationIdFilter.HEADER_NAME,
                        matchesPattern("^[0-9a-fA-F-]{36}$")))
                .andExpect(content().string(containsString("Codice di riferimento da comunicare al Banco:")));
    }

    @Test
    void preservesValidIncomingCorrelationIdAndRejectsUnsafeHeader() {
        assertThat(CorrelationIdFilter.resolveCorrelationId("req-abc-12345"))
                .isEqualTo("req-abc-12345");
        assertThat(CorrelationIdFilter.resolveCorrelationId("bad\nheader"))
                .matches("^[0-9a-fA-F-]{36}$");
        assertThat(CorrelationIdFilter.resolveCorrelationId(null))
                .matches("^[0-9a-fA-F-]{36}$");
    }

    @Test
    void filterLogsStackTraceWithCorrelationIdRethrowsExceptionAndClearsMdc() {
        Logger logger = (Logger) LoggerFactory.getLogger(CorrelationIdFilter.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/banco/test-guasto");
            request.addHeader(CorrelationIdFilter.HEADER_NAME, "cid-test-9999");
            MockHttpServletResponse response = new MockHttpServletResponse();
            FilterChain failingChain = (req, res) -> {
                throw new IllegalStateException("Dettaglio tecnico sensibile");
            };

            assertThatThrownBy(() -> correlationIdFilter.doFilter(request, response, failingChain))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Dettaglio tecnico sensibile");

            assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isNull();
            assertThat(appender.list).anySatisfy(event -> {
                assertThat(event.getFormattedMessage()).contains("cid-test-9999", "/banco/test-guasto");
                assertThat(event.getThrowableProxy()).isNotNull();
                assertThat(event.getThrowableProxy().getMessage()).contains("Dettaglio tecnico sensibile");
            });
        } finally {
            logger.detachAppender(appender);
            MDC.clear();
        }
    }

    @Test
    void errorCorrelationAdviceFallsBackToRequestAttributeWhenMdcIsEmpty() {
        MDC.clear();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(CorrelationIdFilter.REQUEST_ATTRIBUTE, "cid-attr-1234");

        assertThat(errorCorrelationAdvice.correlationId(request)).isEqualTo("cid-attr-1234");
    }

    @Test
    void passwordResetWithoutSmtpLogsNoEmailOrSecretToken() {
        Logger rootLogger = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        rootLogger.addAppender(appender);

        try {
            resetLinkSender.send("mario.rossi@picus.example", "http://localhost:8081/password-reset?token=segreto-123");

            assertThat(appender.list).isNotEmpty();
            assertThat(appender.list).noneSatisfy(event ->
                    assertThat(event.getFormattedMessage())
                            .containsAnyOf("mario.rossi@picus.example", "segreto-123"));
        } finally {
            rootLogger.detachAppender(appender);
        }
    }

    @Test
    void rollingFileAppenderIsConfiguredWithSizeAndTimeBasedPolicy() {
        Logger rootLogger = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        var appender = rootLogger.getAppender("ROLLING_FILE");
        assertThat(appender).isInstanceOf(RollingFileAppender.class);
        RollingFileAppender<?> rollingAppender = (RollingFileAppender<?>) appender;
        assertThat(rollingAppender.getRollingPolicy()).isInstanceOf(SizeAndTimeBasedRollingPolicy.class);
    }
}