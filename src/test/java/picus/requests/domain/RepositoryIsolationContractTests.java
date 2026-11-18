package picus.requests.domain;

import static org.assertj.core.api.Assertions.assertThat;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/**
 * Impedisce di reintrodurre una lettura OPT priva del parametro di organizzazione (K6). Le letture del candidato
 * che risponde dal proprio account sono scoperte dagli identificativi degli erogatori collegati ({@code providerIds}).
 */
class RepositoryIsolationContractTests {
    @Test void everyReadIsScopedOrExplicitlyReservedForBanco() {
        var reads=java.util.stream.Stream.of(ServiceRequestRepository.class, OutcomeNotificationRepository.class)
            .flatMap(type -> Arrays.stream(type.getDeclaredMethods()))
            .filter(method -> method.getName().startsWith("find")).toList();
        assertThat(reads).isNotEmpty();
        for(var method:reads) {
            assertThat(method.getName().endsWith("ForBanco") || Arrays.stream(method.getParameters())
                .anyMatch(parameter -> parameter.getName().equals("organizationId") || parameter.getName().equals("providerIds")))
                .as("Lettura sicura: %s",method.getName()).isTrue();
        }
    }
}
