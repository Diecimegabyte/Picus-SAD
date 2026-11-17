package picus.requests.application;

import static org.assertj.core.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import picus.requests.domain.RequestStatus;
import picus.requests.domain.ServiceRequestRepository;

/** Il seed è spento nei test per default: qui lo si riaccende e si controlla uno stato per richiesta. */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:demo-requests", "picus.demo.requests=true"})
class DemoRequestsInitializerTests {
    @Autowired ServiceRequestRepository requests;

    @Test void seedsOneDemoRequestForEachFinalState() {
        List<RequestStatus> states = requests.findAllForBanco().stream().map(r -> r.getStatus()).toList();
        assertThat(states).containsExactlyInAnyOrder(RequestStatus.INVIATA, RequestStatus.IN_LAVORAZIONE,
            RequestStatus.ACCETTATA, RequestStatus.RIFIUTATA);
    }
}
