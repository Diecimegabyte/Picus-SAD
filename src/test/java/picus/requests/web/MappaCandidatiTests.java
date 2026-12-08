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
    static final Municipality POZZUOLI = new Municipality("063060", "Pozzuoli", "063", "NA");
    static final Municipality QUARTO = new Municipality("063063", "Quarto", "063", "NA");
    final MunicipalityDirectory directory = mock(MunicipalityDirectory.class);

    MappaCandidatiTests() {
        when(directory.findByName("Napoli")).thenReturn(Optional.of(NAPOLI));
        when(directory.findByName("Sant'Agnello")).thenReturn(Optional.of(SANT_AGNELLO));
        when(directory.find("063049")).thenReturn(Optional.of(NAPOLI));
        when(directory.find("063071")).thenReturn(Optional.of(SANT_AGNELLO));
        when(directory.findByName("Pozzuoli")).thenReturn(Optional.of(POZZUOLI));
        when(directory.findByName("Quarto")).thenReturn(Optional.of(QUARTO));
        when(directory.find("063060")).thenReturn(Optional.of(POZZUOLI));
        when(directory.find("063063")).thenReturn(Optional.of(QUARTO));
        when(directory.all()).thenReturn(List.of(NAPOLI, SANT_AGNELLO, POZZUOLI, QUARTO));
        // Pozzuoli confina con Napoli e Quarto, non con Sant'Agnello.
        when(directory.areAdjacent("063060", "063049")).thenReturn(true);
        when(directory.areAdjacent("063060", "063063")).thenReturn(true);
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
            chosen, null, directory, "/banco/requests/x");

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
        var mappa = MappaCandidati.of(List.of(candidate(UUID.randomUUID(), "Napoli")), Map.of(), null, null, directory, "/banco/requests/x");

        assertThat(mappa.scelto()).isNull();
        assertThat(mappa.viewBox()).isEqualTo(mappa.getViewBoxRegione());
    }

    @Test void municipalityLinkFiltersCandidatesByEncodedName() {
        var mappa = MappaCandidati.of(List.of(), Map.of(), null, null, directory, "/banco/requests/x");

        assertThat(mappa.href("063071")).isEqualTo("/banco/requests/x?comune=Sant'Agnello");
        assertThat(mappa.titolo("063071")).isEqualTo("Sant'Agnello: nessun candidato");
    }

    @Test void coloursMunicipalitiesByProximityToTheRequest() {
        // Richiesta da Pozzuoli: candidati a Pozzuoli, a Napoli (confinante) e a Sant'Agnello (lontano); Quarto confina ma è vuoto.
        var mappa = MappaCandidati.of(List.of(candidate(UUID.randomUUID(), "Pozzuoli"),
            candidate(UUID.randomUUID(), "Napoli"), candidate(UUID.randomUUID(), "Sant'Agnello")),
            Map.of(), null, POZZUOLI, directory, "/banco/requests/x");

        assertThat(mappa.livello("063060")).isEqualTo("l4 richiesta");
        assertThat(mappa.livello("063049")).isEqualTo("l3");
        assertThat(mappa.livello("063071")).isEqualTo("l2");
        assertThat(mappa.livello("063063")).isEqualTo("l1");
        assertThat(mappa.titolo("063060")).isEqualTo("Pozzuoli: 1 candidato, 0 pratiche in carico · comune della richiesta");
        assertThat(mappa.titolo("063063")).isEqualTo("Quarto: nessun candidato · confinante con la richiesta");
        assertThat(mappa.titolo("063071")).isEqualTo("Sant'Agnello: 1 candidato, 0 pratiche in carico");
    }

    @Test void requestWithoutCandidatesIsStillMarkedAndFramesItsProvince() {
        var mappa = MappaCandidati.of(List.of(candidate(UUID.randomUUID(), "Sant'Agnello")),
            Map.of(), null, POZZUOLI, directory, "/banco/requests/x");

        assertThat(mappa.livello("063060")).isEqualTo("l1 richiesta");
        assertThat(mappa.viewBox()).isEqualTo("10 20 30 40");
    }

    @Test void centroPicusWorksRemotelyAndIsNotPlacedOnTheMap() {
        // Richiesta da Pozzuoli con il solo Centro disponibile, con sede proprio a Pozzuoli: in tabella è «Da remoto».
        UUID centro = UUID.randomUUID();
        var soloCentro = new ProviderView(centro, "Centro PICUS", ProviderType.CENTRO_PICUS, "Pozzuoli", null, null, 0);
        var mappa = MappaCandidati.of(List.of(soloCentro), Map.of(), centro, POZZUOLI, directory, "/banco/requests/x");

        assertThat(mappa.candidati("063060")).isZero();
        assertThat(mappa.livello("063060")).isEqualTo("l1 richiesta");
        assertThat(mappa.scelto()).isNull();
        assertThat(mappa.corrente("063060")).isNull();
    }

    @Test void candidateIsPlacedWhereItWorksNotAtItsSeat() {
        UUID operatore = UUID.randomUUID();
        // Sede a Sant'Agnello, lontana, ma copre Pozzuoli: conta a Pozzuoli, il comune della richiesta.
        var copre = new ProviderView(operatore, "Operatore", ProviderType.OPERATORE_PAGATO_DAL_BANCO, "Sant'Agnello",
            null, null, 0, "Pozzuoli");
        var mappa = MappaCandidati.of(List.of(copre), Map.of(), operatore, POZZUOLI, directory, "/banco/requests/x");

        assertThat(mappa.livello("063060")).isEqualTo("l4 richiesta");
        assertThat(mappa.livello("063071")).isEqualTo("l0");
        assertThat(mappa.scelto()).isEqualTo(POZZUOLI);
    }
}
