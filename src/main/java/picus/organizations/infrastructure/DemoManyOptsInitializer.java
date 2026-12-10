package picus.organizations.infrastructure;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.domain.Organization;
import picus.organizations.domain.OrganizationKind;
import picus.organizations.domain.OrganizationRepository;

/**
 * Circa sessanta OPT demo in più, distribuite sui comuni reali della Campania, per riempire la mappa del Banco.
 *
 * <p>Solo per la demo locale: dati di fantasia su comuni reali, spento nei test tramite
 * {@code picus.demo.many-opts}. Gli identificativi sono deterministici ({@code picus-demo-opt-N}), così il seed
 * dei progetti ({@code DemoManyOptsOfferedMeasuresInitializer}) ritrova le stesse OPT.
 */
@Component
@Profile("demo")
@ConditionalOnProperty(name = "picus.demo.many-opts", havingValue = "true", matchIfMissing = false)
@Order(1)
@RequiredArgsConstructor
class DemoManyOptsInitializer implements ApplicationRunner {

    /** Quante OPT demo per comune; la concentrazione su Napoli fa vedere i gradienti della mappa. */
    private static final List<Quota> QUOTAS = List.of(
            new Quota("Napoli", 12), new Quota("Pozzuoli", 3), new Quota("Casoria", 3),
            new Quota("Giugliano in Campania", 3), new Quota("Torre del Greco", 3), new Quota("Portici", 2),
            new Quota("Caserta", 4), new Quota("Aversa", 2),
            new Quota("Benevento", 3), new Quota("Avellino", 3), new Quota("Ariano Irpino", 1),
            new Quota("Salerno", 5), new Quota("Battipaglia", 2), new Quota("Eboli", 1),
            new Quota("Nocera Inferiore", 2), new Quota("Cava de' Tirreni", 1), new Quota("Sala Consilina", 1),
            new Quota("Agropoli", 1), new Quota("Ischia", 1), new Quota("Capri", 1),
            new Quota("Marano di Napoli", 1), new Quota("Afragola", 1), new Quota("Acerra", 1),
            new Quota("Nola", 1), new Quota("Sorrento", 1), new Quota("Vico Equense", 1));

    private final OrganizationRepository organizations;
    private final MunicipalityDirectory municipalities;

    @Override
    public void run(ApplicationArguments args) {
        int i = 0;
        for (Quota quota : QUOTAS) {
            var municipality = municipalities.findByName(quota.municipality())
                    .orElseThrow(() -> new IllegalStateException("Comune demo assente: " + quota.municipality()));
            for (int k = 0; k < quota.count(); k++) {
                i++;
                UUID id = demoOptId(i);
                if (!organizations.existsById(id)) {
                    organizations.save(new Organization(
                            id, String.format("OPT demo %02d — %s", i, municipality.name()),
                            municipality.code(), municipality.name(), "Indirizzo demo",
                            String.format("DEMOOPT%02d", i), "Referente demo", OrganizationKind.OPT));
                }
            }
        }
    }

    /** Identificativo deterministico della OPT demo numero {@code i}; deve restare uguale nei due seed. */
    static UUID demoOptId(int i) {
        return UUID.nameUUIDFromBytes(("picus-demo-opt-" + i).getBytes(StandardCharsets.UTF_8));
    }

    private record Quota(String municipality, int count) {
    }
}