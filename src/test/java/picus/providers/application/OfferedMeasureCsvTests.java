package picus.providers.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** CSV dell'offerta delle OPT (US-33): formato di US-17 e neutralizzazione delle formule. */
class OfferedMeasureCsvTests {

    private static String csv(OfferedMeasureCsv.Row... rows) {
        return new String(OfferedMeasureCsv.of(List.of(rows)), StandardCharsets.UTF_8);
    }

    @Test
    void writesBomHeaderAndJoinsTheSlots() {
        String out = csv(new OfferedMeasureCsv.Row("OPT Alpha", "Napoli", "Napoli", "Sostegno psicologico",
            List.of("Lunedì 08:00–13:00", "Venerdì 14:00–18:00")));
        assertThat(out).isEqualTo("﻿OPT;Comune;Provincia;Misura;Fasce settimanali\r\n"
            + "OPT Alpha;Napoli;Napoli;Sostegno psicologico;Lunedì 08:00–13:00, Venerdì 14:00–18:00\r\n");
    }

    @Test
    void neutralizesFormulasInNamesWrittenByUsers() {
        String out = csv(new OfferedMeasureCsv.Row("=HYPERLINK(\"http://x\";\"clic\")", "@Comune", "+Prov", "-Misura", List.of()));
        assertThat(out).contains("\"'=HYPERLINK(\"\"http://x\"\";\"\"clic\"\")\";'@Comune;'+Prov;'-Misura;\r\n");
    }

    @Test
    void quotesSemicolonsAndLineBreaks() {
        assertThat(OfferedMeasureCsv.text("Caritas; sede")).isEqualTo("\"Caritas; sede\"");
        assertThat(OfferedMeasureCsv.text("a\r\nb")).isEqualTo("\"a\r\nb\"");
        assertThat(OfferedMeasureCsv.text(null)).isEmpty();
    }
}
