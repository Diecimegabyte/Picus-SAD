package picus.identity.infrastructure;

import java.time.Clock;
import java.time.Duration;
import org.apache.catalina.connector.Connector;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.web.ServerProperties;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.Ssl;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * HTTPS e limite di richieste per IP (#157). Il TLS è configurazione di Spring Boot ({@code server.ssl.*} da variabili
 * d'ambiente, keystore mai nel repository): questa classe aggiunge solo ciò che la configurazione non fa da sola.
 *
 * <ul>
 *   <li>Un connettore HTTP in più sulla porta {@code picus.security.http-redirect-port}, quando il TLS è attivo:
 *       chi apre l'indirizzo {@code http://} viene rimandato a {@code https://} dalla catena di Spring Security
 *       ({@link SecurityConfiguration}).</li>
 *   <li>Il controllo all'avvio che, con {@code picus.security.require-https=true}, anche {@code picus.base-url} usi
 *       {@code https}: i link nelle email devono puntare all'indirizzo protetto.</li>
 *   <li>Il filtro {@link RequestRateLimitFilter}, subito dopo {@code CorrelationIdFilter} e prima di Spring
 *       Security.</li>
 * </ul>
 *
 * <p>Dietro un reverse proxy fidato (ADR-014, proposta) il TLS lo termina il proxy: non si passa nessun keystore, si
 * imposta {@code server.forward-headers-strategy: native} e {@code require-https} continua a valere sulle richieste
 * che arrivano con {@code X-Forwarded-Proto: http}.
 */
@Configuration
public class HttpsConfiguration {

    /** Subito dopo {@code CorrelationIdFilter}, così anche le risposte 429 hanno il riferimento nel log. */
    static final int RATE_LIMIT_FILTER_ORDER = Ordered.HIGHEST_PRECEDENCE + 1;

    @Bean
    InitializingBean httpsBaseUrlCheck(
            @Value("${picus.security.require-https:false}") boolean requireHttps,
            @Value("${picus.base-url}") String baseUrl) {
        return () -> requireHttpsBaseUrl(requireHttps, baseUrl);
    }

    /**
     * Con HTTPS obbligatorio, {@code picus.base-url} deve iniziare con {@code https://}; altrimenti l'avvio si ferma.
     */
    static void requireHttpsBaseUrl(boolean requireHttps, String baseUrl) {
        if (requireHttps && (baseUrl == null || !baseUrl.regionMatches(true, 0, "https://", 0, "https://".length()))) {
            throw new IllegalStateException("Con PICUS_REQUIRE_HTTPS=true anche PICUS_BASE_URL deve iniziare con "
                    + "https://, perché i link nelle email devono aprire l'indirizzo protetto.");
        }
    }

    @Bean
    WebServerFactoryCustomizer<TomcatServletWebServerFactory> httpRedirectConnector(
            ServerProperties server, @Value("${picus.security.http-redirect-port:0}") int httpRedirectPort) {
        return factory -> {
            if (httpRedirectPort > 0 && Ssl.isEnabled(server.getSsl())) {
                factory.addAdditionalTomcatConnectors(redirectConnector(httpRedirectPort, server.getPort()));
            }
        };
    }

    static Connector redirectConnector(int httpPort, Integer httpsPort) {
        Connector connector = new Connector(TomcatServletWebServerFactory.DEFAULT_PROTOCOL);
        connector.setScheme("http");
        connector.setSecure(false);
        connector.setPort(httpPort);
        if (httpsPort != null && httpsPort > 0) {
            connector.setRedirectPort(httpsPort);
        }
        return connector;
    }

    @Bean
    @ConditionalOnProperty(name = "picus.rate-limit.enabled", havingValue = "true", matchIfMissing = true)
    FilterRegistrationBean<RequestRateLimitFilter> requestRateLimitFilter(
            @Value("${picus.rate-limit.max-requests:300}") int maxRequests,
            @Value("${picus.rate-limit.window:1m}") Duration window,
            @Value("${picus.rate-limit.max-tracked-addresses:10000}") int maxTrackedAddresses,
            @Value("${picus.security.require-https:false}") boolean requireHttps,
            ObjectProvider<Clock> clock) {
        RequestRateLimiter limiter = new RequestRateLimiter(
                maxRequests, window, maxTrackedAddresses, clock.getIfAvailable(Clock::systemUTC));
        FilterRegistrationBean<RequestRateLimitFilter> registration =
                new FilterRegistrationBean<>(new RequestRateLimitFilter(limiter, requireHttps));
        registration.setOrder(RATE_LIMIT_FILTER_ORDER);
        registration.addUrlPatterns("/*");
        return registration;
    }
}
