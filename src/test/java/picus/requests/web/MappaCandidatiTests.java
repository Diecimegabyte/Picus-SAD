package picus.requests.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import picus.organizations.api.Municipality;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.api.Province;
import picus.providers.api.ProviderType;
import picus.providers.api.ProviderView;
import picus.requests.application.CandidateLoad;

class MappaCandidatiTests {
    static final Municipality NAPOLI = new Municipality("063049", "Napoli", "063", "NA");
    static final Municipality SANT_AGNELLO = new Municipality("063071", "Sant'Agnello", "063", "NA");
    final MunicipalityDirectory directory = mock(MunicipalityDirectory.class);

    MappaCandidatiTests() {
        when(directory.findByName("Napoli")).thenReturn(Optional.of(NAPOLI));
        when(directory.findByName("Sant'Agnello")).thenReturn(Optional.of(SANT_AGNELLO));
        when(directory.find("063049")).thenReturn(Optional.of(NAPOLI));
        when(directory.find("063071")).thenReturn(Optional.of(SANT_AGNELLO));
        when(directory.provinces()).thenReturn(List.of(new Province("063", "Napoli", "NA", "10 20 30 40")));
    }

    static ProviderView candidate(UUID id, String comune) {
        return new ProviderView(id, "Erogatore", ProviderType.OPT_EROGATRICE, comune, null, null, 0);
    }

    @Test void countsCandidatesPerMunicipalityAndFocusesTheChosenOne() {
        UUID chosen = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        var mappa = MappaCandidati.of(List.of(candidate(other, "Napoli"), candidate(chosen, "Napoli"),
            candidate(UUID.randomUUID(), "Comune sconosciuto")),
            Map.of(other, new CandidateLoad(List.of(), 2, 1), chosen, new CandidateLoad(List.of(), 0, 1)),
            chosen, directory, "/banco/requests/x");

        assertThat(mappa.candidati("063049")).isEqualTo(2);
        assertThat(mappa.livello("063049")).isEqualTo("l2");
        assertThat(mappa.livello("063071")).isEqualTo("l0");
        assertThat(mappa.corrente("063049")).isEqualTo("true");
        assertThat(mappa.corrente("063071")).isNull();
        assertThat(mappa.viewBox()).isEqualTo("10 20 30 40");
        // US-31: il titolo del comune somma le pratiche in carico (accettate nel trimestre e in attesa) dei suoi candidati.
        assertThat(mappa.titolo("063049")).isEqualTo("Napoli: 2 candidati, 4 pratiche in carico");
    }

    @Test void withoutAChoiceTheMapShowsTheWholeRegion() {
        var mappa = MappaCandidati.of(List.of(candidate(UUID.randomUUID(), "Napoli")), Map.of(), null, directory, "/banco/requests/x");

        assertThat(mappa.scelto()).isNull();
        assertThat(mappa.viewBox()).isEqualTo(mappa.getViewBoxRegione());
    }

    @Test void municipalityLinkFiltersCandidatesByEncodedName() {
        var mappa = MappaCandidati.of(List.of(), Map.of(), null, directory, "/banco/requests/x");

        assertThat(mappa.href("063071")).isEqualTo("/banco/requests/x?q=Sant'Agnello");
        assertThat(mappa.titolo("063071")).isEqualTo("Sant'Agnello: nessun candidato");
    }
}
