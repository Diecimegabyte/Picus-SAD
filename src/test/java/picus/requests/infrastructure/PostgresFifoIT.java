package picus.requests.infrastructure;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import picus.spike.persistence.PostgresSpikeDatabase;

@SpringBootTest
class PostgresFifoIT extends AbstractFifoContract {
    @DynamicPropertySource static void database(DynamicPropertyRegistry properties) {
        PostgresSpikeDatabase.configure(properties);
    }
}
