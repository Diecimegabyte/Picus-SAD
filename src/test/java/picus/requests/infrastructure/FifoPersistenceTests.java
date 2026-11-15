package picus.requests.infrastructure;

import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:fifo-contract;DB_CLOSE_DELAY=-1")
class FifoPersistenceTests extends AbstractFifoContract { }
