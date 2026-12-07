package picus.requests.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import picus.providers.api.ProviderType;
import picus.providers.api.ProviderView;
import picus.requests.web.CandidatoProposto.Vicinanza;

class CandidatoPropostoTests {
    static final UUID OPERATORE = UUID.randomUUID();
    static final UUID OPT = UUID.randomUUID();
    static final UUID CENTRO = UUID.randomUUID();

    static ProviderView provider(UUID id, ProviderType type, int rank) {
        return new ProviderView(id, "Erogatore", type, "Pozzuoli", null, null, rank);
    }

    @Test void explainsProximityAndLoadAndMarksTheSuggested() {
        var righe = CandidatoProposto.elenco(List.of(
                provider(OPERATORE, ProviderType.OPERATORE_PAGATO_DAL_BANCO, 0),
                provider(OPT, ProviderType.OPT_EROGATRICE, 1),
                provider(CENTRO, ProviderType.CENTRO_PICUS, 0)),
            OPERATORE, Map.of(OPT, 2L), true);

        assertThat(righe).extracting(CandidatoProposto::vicinanza)
            .containsExactly(Vicinanza.STESSO_COMUNE, Vicinanza.CONFINANTE, Vicinanza.REMOTO);
        assertThat(righe).extracting(CandidatoProposto::carico)
            .containsExactly("Nessun appuntamento accettato", "2 appuntamenti accettati", "Nessun appuntamento accettato");
        assertThat(righe.get(0).suggerito()).isTrue();
        assertThat(righe.get(0).motivo()).isNull();
        assertThat(righe.get(1).suggerito()).isFalse();
        assertThat(righe.get(2).motivo()).isEqualTo("In fondo: ci sono erogatori nella zona della richiesta.");
    }

    @Test void centroSuggestedBecauseNobodyIsNearby() {
        var righe = CandidatoProposto.elenco(List.of(
                provider(CENTRO, ProviderType.CENTRO_PICUS, 2),
                provider(OPT, ProviderType.OPT_EROGATRICE, 2)),
            CENTRO, Map.of(), true);

        assertThat(righe.get(0).motivo())
            .isEqualTo("Nessun erogatore nello stesso comune o in un comune confinante: il Centro PICUS lavora da remoto.");
        assertThat(righe.get(1).vicinanza()).isEqualTo(Vicinanza.LONTANO);
    }

    @Test void withoutTheRequestMunicipalityNoProximityIsClaimed() {
        var righe = CandidatoProposto.elenco(List.of(provider(OPT, ProviderType.OPT_EROGATRICE, 2)),
            OPT, Map.of(OPT, 1L), false);

        assertThat(righe.get(0).vicinanza()).isNull();
        assertThat(righe.get(0).carico()).isEqualTo("1 appuntamento accettato");
    }

    @Test void centroSuggestedWithoutTheRequestMunicipalitySaysTheReferenceIsMissing() {
        var righe = CandidatoProposto.elenco(List.of(provider(CENTRO, ProviderType.CENTRO_PICUS, 2)),
            CENTRO, Map.of(), false);

        assertThat(righe.get(0).motivo())
            .isEqualTo("Manca il comune della richiesta per valutare la vicinanza: il Centro PICUS lavora da remoto.");
    }

    @Test void showsWhereTheCandidateWorksAndKeepsTheSeatApart() {
        // Operatore con sede a Casoria che copre Napoli, comune della richiesta.
        var copre = new ProviderView(OPERATORE, "Operatore", ProviderType.OPERATORE_PAGATO_DAL_BANCO, "Casoria",
            null, null, 0, "Napoli");
        var righe = CandidatoProposto.elenco(List.of(copre, provider(OPT, ProviderType.OPT_EROGATRICE, 1)),
            OPERATORE, Map.of(), true);

        assertThat(righe.get(0).comune()).isEqualTo("Napoli");
        assertThat(righe.get(0).sede()).isEqualTo("Casoria");
        assertThat(righe.get(1).comune()).isEqualTo("Pozzuoli");
        assertThat(righe.get(1).sede()).isNull();
    }
}
