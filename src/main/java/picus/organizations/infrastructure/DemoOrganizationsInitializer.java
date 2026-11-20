package picus.organizations.infrastructure;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import picus.organizations.domain.Organization;
import picus.organizations.domain.OrganizationKind;
import picus.organizations.domain.OrganizationRepository;

/**
 * Crea all'avvio l'anagrafica delle due OPT demo, se non esiste già.
 *
 * <p>Solo per la demo locale. Gli identificativi devono coincidere con
 * {@code picus.identity.infrastructure.DemoUsersInitializer.OPT_ALPHA_ID} e {@code OPT_BETA_ID}, così
 * gli account demo degli Operatori OPT hanno un'anagrafica (US-01). I comuni sono reali (codici ISTAT);
 * gli altri dati sono di fantasia.
 */
@Component
@Order(1) // prima del seed delle richieste demo, che usa questi account e organizzazioni
@RequiredArgsConstructor
class DemoOrganizationsInitializer implements ApplicationRunner {

    static final UUID OPT_ALPHA_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID OPT_BETA_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private final OrganizationRepository organizations;

    @Override
    public void run(ApplicationArguments args) {
        createIfMissing(OPT_ALPHA_ID, "OPT Alpha", "063049", "Napoli", "DEMOALFA0000001", "Referente Alfa demo");
        createIfMissing(OPT_BETA_ID, "OPT Beta", "063060", "Pozzuoli", "DEMOBETA0000002", "Referente Beta demo");
    }

    private void createIfMissing(UUID id, String name, String municipalityCode, String municipality,
            String taxCode, String contactPerson) {
        if (!organizations.existsById(id)) {
            organizations.save(new Organization(
                id, name, municipalityCode, municipality, "Indirizzo demo", taxCode, contactPerson,
                OrganizationKind.OPT));
        }
    }
}
