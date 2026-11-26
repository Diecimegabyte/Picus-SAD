package picus.providers.domain;

import static org.assertj.core.api.Assertions.*;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ProviderTests {
    @Test void offeringCannotBeChangedThroughConstructorInputOrGetter() {
        UUID measure = UUID.randomUUID();
        var measures = new HashSet<>(Set.of(measure));
        var provider = new Provider(UUID.randomUUID(), "  Erogatore demo  ", ProviderKind.OPT_EROGATRICE, " Comune demo ", measures);
        measures.clear();
        assertThat(provider.getOfferedMeasureIds()).containsExactly(measure);
        assertThat(provider.getDisplayName()).isEqualTo("Erogatore demo");
        assertThat(provider.getMunicipality()).isEqualTo("Comune demo");
        assertThatThrownBy(() -> provider.getOfferedMeasureIds().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @ParameterizedTest @NullAndEmptySource @ValueSource(strings = {" ", "\t"})
    void nameAndMunicipalityAreRequired(String text) {
        assertThatThrownBy(() -> new Provider(UUID.randomUUID(), text, ProviderKind.CENTRO_PICUS, "Comune", Set.of()))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Provider(UUID.randomUUID(), "Centro", ProviderKind.CENTRO_PICUS, text, Set.of()))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test void identifiersAndKindCannotBeMissing() {
        assertThatThrownBy(() -> new Provider(null, "Centro", ProviderKind.CENTRO_PICUS, "Comune", Set.of()))
            .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Provider(UUID.randomUUID(), "Centro", null, "Comune", Set.of()))
            .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Provider(UUID.randomUUID(), "Centro", ProviderKind.CENTRO_PICUS, "Comune", null))
            .isInstanceOf(NullPointerException.class);
    }

    @Test void updateCoverageReplacesNameMunicipalityCodesAndMeasures() {
        UUID oldMeasure = UUID.randomUUID();
        UUID newMeasure = UUID.randomUUID();
        var provider = new Provider(UUID.randomUUID(), "Operatore", ProviderKind.OPERATORE_OPT, "Salerno",
            Set.of(oldMeasure), UUID.randomUUID(), null);

        provider.updateCoverage("  Operatore nuovo ", " Napoli ", Set.of("063049", "063060"), Set.of(newMeasure));

        assertThat(provider.getDisplayName()).isEqualTo("Operatore nuovo");
        assertThat(provider.getMunicipality()).isEqualTo("Napoli");
        assertThat(provider.getCoveredMunicipalityCodes()).containsExactlyInAnyOrder("063049", "063060");
        assertThat(provider.getOfferedMeasureIds()).containsExactly(newMeasure);
    }

    @ParameterizedTest @ValueSource(strings = {"63049", "06304A", "0630490"})
    void coveredMunicipalityCodesMustBeSixDigits(String code) {
        var provider = new Provider(UUID.randomUUID(), "Centro", ProviderKind.CENTRO_PICUS, "Napoli", Set.of());

        assertThatThrownBy(() -> provider.updateCoverage("Centro", "Napoli", Set.of(code), Set.of()))
            .isInstanceOf(IllegalArgumentException.class).hasMessage("Codice ISTAT non valido: " + code);
        assertThat(provider.getCoveredMunicipalityCodes()).isEmpty();
    }

    @Test void updateCoverageRejectsBlankName() {
        var provider = new Provider(UUID.randomUUID(), "Centro", ProviderKind.CENTRO_PICUS, "Napoli", Set.of());

        assertThatThrownBy(() -> provider.updateCoverage(" ", "Napoli", Set.of(), Set.of()))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(provider.getDisplayName()).isEqualTo("Centro");
    }
}
