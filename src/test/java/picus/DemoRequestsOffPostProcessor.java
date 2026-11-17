package picus;

import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Spegne il seed delle richieste demo nei test (registrato in META-INF/spring.factories): altrimenti
 * le richieste comparirebbero nelle code FIFO e nei conteggi dei test. Ha priorità più bassa delle
 * proprietà inline di @SpringBootTest, quindi un test può riaccenderlo.
 */
public class DemoRequestsOffPostProcessor implements EnvironmentPostProcessor {
    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        environment.getPropertySources().addLast(
            new MapPropertySource("demo-requests-off", Map.of("picus.demo.requests", "false")));
    }
}
