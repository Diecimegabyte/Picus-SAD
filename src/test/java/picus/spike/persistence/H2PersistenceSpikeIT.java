package picus.spike.persistence;

import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:persistence-spike;DB_CLOSE_DELAY=-1")
class H2PersistenceSpikeIT extends AbstractPersistenceSpike { }
