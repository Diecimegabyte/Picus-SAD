package picus.requests.domain;

import static org.assertj.core.api.Assertions.assertThat;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Impedisce di reintrodurre una lettura OPT priva del parametro di organizzazione (K6). */
class RepositoryIsolationContractTests {
    @Test void everyReadIsScopedOrExplicitlyReservedForBanco() {
        var reads=Arrays.stream(ServiceRequestRepository.class.getDeclaredMethods())
            .filter(method -> method.getName().startsWith("find")).toList();
        assertThat(reads).isNotEmpty();
        for(var method:reads) {
            assertThat(method.getName().endsWith("ForBanco") || Arrays.stream(method.getParameters())
                .anyMatch(parameter -> parameter.getName().equals("organizationId")))
                .as("Lettura sicura: %s",method.getName()).isTrue();
        }
    }
}
