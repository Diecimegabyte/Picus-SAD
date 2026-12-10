package picus.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * HTTPS vero con il TLS in Spring Boot (#157): keystore PKCS12 generato con {@code keytool} e passato come
 * configurazione esterna, connettore HTTP che rimanda a HTTPS, HSTS e cookie di sessione {@code Secure}. È la stessa
 * procedura del certificato self-signed della demo ({@code docs/sviluppo/01-ambiente-e-comandi.md}).
 *
 * <p>Il limite per IP è acceso con una soglia bassa: il redirect HTTP deve arrivare anche a quota esaurita, mentre le
 * richieste HTTPS oltre la soglia ricevono 429. I test condividono il contatore di 127.0.0.1, quindi hanno un ordine.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class HttpsServerTests {

    private static final int MAX_REQUESTS = 3;

    private static final String PASSWORD = "solo-per-il-test";

    @TempDir
    static Path keystoreDirectory;

    private static int httpsPort;
    private static int httpPort;
    private static Path keystore;

    @DynamicPropertySource
    static void tls(DynamicPropertyRegistry registry) throws Exception {
        keystore = keystoreDirectory.resolve("picus-test.p12");
        generateSelfSignedKeystore(keystore);
        httpsPort = freePort();
        httpPort = freePort();
        registry.add("server.port", () -> httpsPort);
        registry.add("server.ssl.key-store", () -> keystore.toUri().toString());
        registry.add("server.ssl.key-store-password", () -> PASSWORD);
        registry.add("server.ssl.key-store-type", () -> "PKCS12");
        registry.add("picus.security.require-https", () -> "true");
        registry.add("picus.security.http-redirect-port", () -> httpPort);
        registry.add("picus.base-url", () -> "https://localhost:" + httpsPort);
        registry.add("picus.rate-limit.enabled", () -> "true");
        registry.add("picus.rate-limit.max-requests", () -> MAX_REQUESTS);
        registry.add("picus.rate-limit.window", () -> "1h");
    }

    @Test
    @Order(1)
    void theApplicationAnswersOverTlsWithHstsAndASecureSessionCookie() throws Exception {
        HttpResponse<String> response = client().send(
                HttpRequest.newBuilder(URI.create("https://localhost:" + httpsPort + "/login")).build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Strict-Transport-Security")).hasValueSatisfying(
                value -> assertThat(value).contains("max-age=31536000"));
        assertThat(response.headers().allValues("Set-Cookie"))
                .anySatisfy(cookie -> assertThat(cookie).startsWith("JSESSIONID=").contains("Secure", "HttpOnly"));
    }

    @Test
    @Order(2)
    void theHttpPortRedirectsToTheHttpsPort() throws Exception {
        assertRedirectedToHttps();
    }

    @Test
    @Order(3)
    void overTheLimitHttpsAnswers429ButHttpIsStillRedirected() throws Exception {
        // Le richieste HTTP del test precedente non si contano: resta da consumare la quota HTTPS.
        HttpResponse<String> response;
        int sent = 0;
        do {
            response = get("https://localhost:" + httpsPort + "/login");
            sent++;
        } while (response.statusCode() == 200 && sent <= MAX_REQUESTS);

        // Il 429 passa dagli header di Spring Security: HSTS insieme a Retry-After.
        assertThat(response.statusCode()).isEqualTo(429);
        assertThat(response.headers().firstValue("Retry-After")).isPresent();
        assertThat(response.headers().firstValue("Strict-Transport-Security")).hasValueSatisfying(
                value -> assertThat(value).contains("max-age=31536000"));
        assertThat(response.headers().firstValue("X-Content-Type-Options")).contains("nosniff");
        for (int i = 0; i <= MAX_REQUESTS; i++) {
            assertRedirectedToHttps();
        }
    }

    private static void assertRedirectedToHttps() throws Exception {
        HttpResponse<String> response = get("http://localhost:" + httpPort + "/login?expired");

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers().firstValue("Location"))
                .contains("https://localhost:" + httpsPort + "/login?expired");
    }

    private static HttpResponse<String> get(String url) throws Exception {
        return client().send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private static HttpClient client() throws Exception {
        KeyStore trusted = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(keystore)) {
            trusted.load(in, PASSWORD.toCharArray());
        }
        TrustManagerFactory trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        trust.init(trusted);
        SSLContext ssl = SSLContext.getInstance("TLS");
        ssl.init(null, trust.getTrustManagers(), null);
        return HttpClient.newBuilder().sslContext(ssl).followRedirects(HttpClient.Redirect.NEVER).build();
    }

    /** Stesso comando della procedura documentata per la demo, con validità di un giorno. */
    private static void generateSelfSignedKeystore(Path target) throws IOException, InterruptedException {
        Path keytool = Path.of(System.getProperty("java.home"), "bin", "keytool");
        Process process = new ProcessBuilder(List.of(keytool.toString(),
                "-genkeypair", "-alias", "picus", "-keyalg", "RSA", "-keysize", "2048",
                "-storetype", "PKCS12", "-keystore", target.toString(), "-storepass", PASSWORD,
                "-dname", "CN=localhost", "-ext", "SAN=dns:localhost,ip:127.0.0.1", "-validity", "1"))
                .redirectErrorStream(true)
                .start();
        String output = new String(process.getInputStream().readAllBytes());
        if (!process.waitFor(60, TimeUnit.SECONDS) || process.exitValue() != 0) {
            throw new IllegalStateException("keytool non è riuscito a creare il keystore: " + output);
        }
    }

    private static int freePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
