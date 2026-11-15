package picus.spike.persistence;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
class PostgresPersistenceSpikeIT extends AbstractPersistenceSpike {
    @DynamicPropertySource static void database(DynamicPropertyRegistry properties) {
        PostgresSpikeDatabase.configure(properties);
    }
}
