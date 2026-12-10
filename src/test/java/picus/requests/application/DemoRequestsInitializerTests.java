package picus.requests.application;

import static org.assertj.core.api.Assertions.*;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import picus.requests.domain.RequestStatus;
import picus.requests.domain.ServiceRequestRepository;

/** Il seed è spento nei test per default: qui lo si riaccende e si controlla uno stato per richiesta. */
@ActiveProfiles("demo")
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:demo-requests", "picus.demo.requests=true",
        "picus.demo.offered-measures=true"})
class DemoRequestsInitializerTests {
    @Autowired ServiceRequestRepository requests;

    @Test void seedsOneDemoRequestForEachFinalState() {
        List<RequestStatus> states = requests.findAllForBanco().stream().map(r -> r.getStatus()).toList();
        assertThat(states).containsExactlyInAnyOrder(RequestStatus.INVIATA, RequestStatus.IN_LAVORAZIONE,
                RequestStatus.ACCETTATA, RequestStatus.RIFIUTATA);
    }

    /** La richiesta di Alpha su «Educativa alimentare» va all'OPT Beta, non al richiedente. */
    @Test @Transactional void acceptedDemoRequestWasProposedToOptBeta() {
        UUID optBetaProfile = UUID.fromString("55555555-5555-5555-5555-555555555555");
        assertThat(requests.findAllForBanco()).filteredOn(r -> r.getStatus() == RequestStatus.ACCETTATA)
                .singleElement().satisfies(r -> assertThat(r.getProposals())
                        .extracting(p -> p.getProviderId()).containsExactly(optBetaProfile));
    }
}