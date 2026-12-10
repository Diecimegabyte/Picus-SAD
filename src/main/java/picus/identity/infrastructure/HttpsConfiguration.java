package picus.identity.infrastructure;

import java.net.URI;
import java.net.URISyntaxException;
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
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * HTTPS e limite di richieste per IP (#157). Il TLS è configurazione di Spring Boot ({@code server.ssl.*} da variabili
 * d'ambiente, keystore mai nel repository): questa classe aggiunge solo ciò che la configurazione non fa da sola.
 *
 * <ul>
 *   <li>Un connettore HTTP in più sulla porta {@code picus.security.http-redirect-port}, quando il TLS è attivo:
 *       chi apre l'indirizzo {@code http://} viene rimandato a {@code https://} dalla catena di Spring Security
 *       ({@link SecurityConfiguration}).</li>
 *   <li>Il controllo all'avvio che, con {@code picus.security.require-https=true}, {@code picus.base-url} sia un URI
 *       {@code https} assoluto con host: i link nelle email devono puntare all'indirizzo protetto di PICUS.</li>
 *   <li>Il {@link RequestRateLimiter} usato da {@link RequestRateLimitFilter}. Il filtro sta nella catena di Spring
 *       Security subito dopo {@code HeaderWriterFilter} ({@link SecurityConfiguration}): il 429 riceve HSTS e gli
 *       altri header di sicurezza, e il limite scatta comunque prima di CSRF e autenticazione.</li>
 * </ul>
 *
 * <p>Dietro un reverse proxy fidato (ADR-014, proposta) il TLS lo termina il proxy: non si passa nessun keystore, si
 * imposta {@code server.forward-headers-strategy: native} e {@code require-https} continua a valere sulle richieste
 * che arrivano con {@code X-Forwarded-Proto: http}.
 */
@Configuration
public class HttpsConfiguration {

    @Bean
    InitializingBean httpsBaseUrlCheck(
            @Value("${picus.security.require-https:false}") boolean requireHttps,
            @Value("${picus.base-url}") String baseUrl) {
        return () -> requireHttpsBaseUrl(requireHttps, baseUrl);
    }

    /**
     * Con HTTPS obbligatorio, {@code picus.base-url} deve essere un URI assoluto {@code https} con host, senza
     * credenziali, query, frammento o barra finale: i link si costruiscono aggiungendo un percorso (per esempio
     * {@code /password-reset?token=...}). Altrimenti l'avvio si ferma.
     */
    static void requireHttpsBaseUrl(boolean requireHttps, String baseUrl) {
        if (requireHttps && !isHttpsBaseUrl(baseUrl)) {
            throw new IllegalStateException("Con PICUS_REQUIRE_HTTPS=true PICUS_BASE_URL deve essere l'indirizzo "
                    + "pubblico di PICUS in https, con host e senza barra finale (per esempio https://picus.example), "
                    + "perché i link nelle email devono aprire l'indirizzo protetto.");
        }
    }

    private static boolean isHttpsBaseUrl(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return false;
        }
        URI uri;
        try {
            uri = new URI(baseUrl);
        } catch (URISyntaxException e) {
            return false;
        }
        String path = uri.getRawPath();
        return uri.isAbsolute()
                && "https".equalsIgnoreCase(uri.getScheme())
                && uri.getHost() != null && !uri.getHost().isBlank()
                && uri.getRawUserInfo() == null
                && uri.getRawQuery() == null
                && uri.getRawFragment() == null
                && (path == null || !path.endsWith("/"));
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

    /** Contatori del limite per IP; il filtro che li usa è aggiunto alla catena in {@link SecurityConfiguration}. */
    @Bean
    @ConditionalOnProperty(name = "picus.rate-limit.enabled", havingValue = "true", matchIfMissing = true)
    RequestRateLimiter requestRateLimiter(
            @Value("${picus.rate-limit.max-requests:300}") int maxRequests,
            @Value("${picus.rate-limit.window:1m}") Duration window,
            @Value("${picus.rate-limit.max-tracked-addresses:10000}") int maxTrackedAddresses,
            ObjectProvider<Clock> clock) {
        return new RequestRateLimiter(maxRequests, window, maxTrackedAddresses, clock.getIfAvailable(Clock::systemUTC));
    }
}
