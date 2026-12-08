package picus.communications.infrastructure;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import picus.communications.domain.CompositionMethod;
import picus.communications.domain.RecipientGroup;
import picus.communications.domain.RecipientGroupRepository;
import picus.communications.domain.RecipientGroupTarget;

/**
 * Crea all'avvio alcuni gruppi di destinatari demo (US-24), se non esistono già.
 *
 * <p>Solo per la demo locale su H2. Copre i tre casi della storia: gruppi di OPT per tipologia,
 * un gruppo di OPT scelte a mano e un gruppo di operatori per tipologia. Gli identificativi delle OPT
 * sono quelli fissi del seed di {@code organizations} (regola 4: nessun import dei suoi interni);
 * se un'OPT manca, il gruppo la ignora nella risoluzione.
 */
@Component
@Profile("demo")
@Order(2) // dopo il seed di organizzazioni e account (@Order(1))
@RequiredArgsConstructor
class DemoRecipientGroupsInitializer implements ApplicationRunner {

    private static final String AUTHOR = "operatore-banco";
    private static final UUID PARROCCHIA_NAPOLI_ID = UUID.fromString("a0000000-0000-4000-8000-000000000001");
    private static final UUID PARROCCHIA_POZZUOLI_ID = UUID.fromString("a0000000-0000-4000-8000-000000000002");
    private static final UUID PROTEZIONE_CIVILE_POZZUOLI_ID = UUID.fromString("a0000000-0000-4000-8000-000000000004");

    private final RecipientGroupRepository recipientGroups;

    @Override
    public void run(ApplicationArguments args) {
        createIfMissing("Parrocchie", "Tutte le OPT di tipologia Parrocchia, comprese quelle registrate in futuro.",
                RecipientGroupTarget.OPT, CompositionMethod.TIPOLOGIA, "Parrocchia", Set.of());
        createIfMissing("Comuni", "Le amministrazioni comunali convenzionate.",
                RecipientGroupTarget.OPT, CompositionMethod.TIPOLOGIA, "Comune", Set.of());
        createIfMissing("Protezioni Civili", "Per gli avvisi di emergenza e le allerte meteo.",
                RecipientGroupTarget.OPT, CompositionMethod.TIPOLOGIA, "Protezione Civile", Set.of());
        createIfMissing("Napoli e Pozzuoli", "OPT scelte a mano per le comunicazioni su Napoli e Pozzuoli.",
                RecipientGroupTarget.OPT, CompositionMethod.MANUALE, null,
                Set.of(PARROCCHIA_NAPOLI_ID, PARROCCHIA_POZZUOLI_ID, PROTEZIONE_CIVILE_POZZUOLI_ID));
        createIfMissing("Operatori interni", "Gli operatori pagati dal Banco di tipologia Interno.",
                RecipientGroupTarget.OPERATORE, CompositionMethod.TIPOLOGIA, "Interno", Set.of());
    }

    private void createIfMissing(String name, String description, RecipientGroupTarget target,
                                 CompositionMethod composition, String typology, Set<UUID> members) {
        if (!recipientGroups.existsByNameIgnoreCase(name)) {
            recipientGroups.save(new RecipientGroup(
                    name, description, target, composition, typology, members, AUTHOR, Instant.now()));
        }
    }
}