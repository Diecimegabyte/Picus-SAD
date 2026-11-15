package picus.spike.persistence;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
class PostgresPersistenceSpikeIT extends AbstractPersistenceSpike {
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry properties) {
        if (!"true".equals(System.getenv("SPIKE_DISPOSABLE_DATABASE"))) {
            throw new IllegalStateException("Lo spike richiede un database temporaneo esplicitamente autorizzato.");
        }
        String url = required("SPIKE_JDBC_URL");
        if (!url.matches("jdbc:postgresql://(?:127\\.0\\.0\\.1|localhost):[0-9]+/picus_spike_[a-z0-9_]+")) {
            throw new IllegalStateException("Usare un database locale temporaneo con prefisso picus_spike_.");
        }
        properties.add("spring.datasource.url", () -> url);
        properties.add("spring.datasource.username", () -> required("SPIKE_DB_USER"));
        properties.add("spring.datasource.password", () -> required("SPIKE_DB_PASSWORD"));
        properties.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
    }

    private static String required(String key) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) throw new IllegalStateException("Variabile richiesta: " + key);
        return value;
    }
}
