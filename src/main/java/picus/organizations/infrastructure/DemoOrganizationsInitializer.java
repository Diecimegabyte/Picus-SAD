package picus.organizations.infrastructure;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import picus.organizations.domain.Organization;
import picus.organizations.domain.OrganizationKind;
import picus.organizations.domain.OrganizationRepository;

/**
 * Crea all'avvio l'anagrafica delle OPT demo, se non esiste già.
 *
 * <p>Solo per la demo locale. Gli identificativi di Alpha e Beta devono coincidere con
 * {@code picus.identity.infrastructure.DemoUsersInitializer.OPT_ALPHA_ID} e {@code OPT_BETA_ID}, così
 * gli account demo degli Operatori OPT hanno un'anagrafica (US-01). Le altre OPT non hanno account:
 * servono a provare i gruppi di destinatari per tipologia (US-24), con almeno due OPT per tipologia.
 * I comuni sono reali (codici ISTAT); gli altri dati sono di fantasia.
 */
@Component
@Profile("demo")
@Order(1) // prima del seed delle richieste demo, che usa questi account e organizzazioni
@RequiredArgsConstructor
class DemoOrganizationsInitializer implements ApplicationRunner {

    static final UUID OPT_ALPHA_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID OPT_BETA_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private final OrganizationRepository organizations;

    @Override
    public void run(ApplicationArguments args) {
        createIfMissing(OPT_ALPHA_ID, "OPT Alpha", "063049", "Napoli", "DEMOALFA0000001", "Referente Alfa demo", "Parrocchia");
        createIfMissing(OPT_BETA_ID, "OPT Beta", "063060", "Pozzuoli", "DEMOBETA0000002", "Referente Beta demo", "Comune");
        // OPT aggiuntive per US-24: gli identificativi sono ripresi da DemoRecipientGroupsInitializer di communications.
        createIfMissing(demoId(1), "Parrocchia Santa Lucia (demo)", "063049", "Napoli", "DEMOOPT00000001", "Referente demo 1", "Parrocchia");
        createIfMissing(demoId(2), "Parrocchia San Vito (demo)", "063060", "Pozzuoli", "DEMOOPT00000002", "Referente demo 2", "Parrocchia");
        createIfMissing(demoId(3), "Comune di Casalnuovo (demo)", "063017", "Casalnuovo di Napoli", "DEMOOPT00000003", "Referente demo 3", "Comune");
        createIfMissing(demoId(4), "Protezione Civile Pozzuoli (demo)", "063060", "Pozzuoli", "DEMOOPT00000004", "Referente demo 4", "Protezione Civile");
        createIfMissing(demoId(5), "Protezione Civile Portici (demo)", "063059", "Portici", "DEMOOPT00000005", "Referente demo 5", "Protezione Civile");
        createIfMissing(demoId(6), "Associazione Mensa Solidale (demo)", "063049", "Napoli", "DEMOOPT00000006", "Referente demo 6", "Altro");
    }

    /** Identificativi fissi delle OPT demo aggiuntive: {@code a0000000-0000-4000-8000-00000000000n}. */
    static UUID demoId(int n) {
        return UUID.fromString("a0000000-0000-4000-8000-%012d".formatted(n));
    }

    private void createIfMissing(UUID id, String name, String municipalityCode, String municipality,
                                 String taxCode, String contactPerson, String category) {
        if (!organizations.existsById(id)) {
            organizations.save(new Organization(
                    id, name, municipalityCode, municipality, "Indirizzo demo", taxCode, contactPerson,
                    OrganizationKind.OPT, category));
        }
    }
}