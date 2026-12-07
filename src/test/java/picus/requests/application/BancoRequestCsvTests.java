package picus.requests.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import picus.requests.domain.RecipientType;
import picus.requests.domain.RequestStatus;

/** CSV dell'elenco pratiche del Banco (US-33): formato di US-17 e neutralizzazione delle formule. */
class BancoRequestCsvTests {

    private static BancoRequestRow row(long number, String measure, RequestStatus status, Integer position, long waitingDays) {
        return new BancoRequestRow(UUID.randomUUID(), number, measure, RecipientType.NUCLEO,
            Instant.parse("2026-11-30T09:15:00Z"), status, true, position, waitingDays);
    }

    private static String csv(List<BancoRequestRow> rows) {
        return new String(BancoRequestCsv.of(rows), StandardCharsets.UTF_8);
    }

    @Test
    void writesBomHeaderAndOneLinePerRowInItalianTime() {
        String out = csv(List.of(row(7, "Sostegno psicologico", RequestStatus.INVIATA, 1, 3),
            row(5, "Educativa alimentare", RequestStatus.ACCETTATA, null, 0)));

        assertThat(out).startsWith("﻿Numero;Misura;Destinatario;Arrivata il;Stato;Posizione in coda;Giorni di attesa\r\n");
        assertThat(out.split("\r\n")).hasSize(3);
        assertThat(out).contains(RequestReference.format(7L) + ";Sostegno psicologico;"
            + RecipientType.NUCLEO.getLabel() + ";30/11/2026 10:15;Inviata;1;3\r\n");
        assertThat(out).contains(RequestReference.format(5L) + ";Educativa alimentare;"
            + RecipientType.NUCLEO.getLabel() + ";30/11/2026 10:15;Accettata;;\r\n");
    }

    @Test
    void neutralizesCellsThatStartLikeAFormula() {
        for (String formula : List.of("=HYPERLINK(\"http://x\")", "+39 333", "-1+1", "@SUM(A1)")) {
            String out = csv(List.of(row(1, formula, RequestStatus.INVIATA, 1, 0)));
            assertThat(out).doesNotContain(";" + formula + ";");
            assertThat(out).containsAnyOf(";'" + formula + ";", ";\"'" + formula.replace("\"", "\"\"") + "\";");
        }
    }

    @Test
    void quotesSemicolonsQuotesAndLineBreaks() {
        assertThat(BancoRequestCsv.text("Cibo; vestiti")).isEqualTo("\"Cibo; vestiti\"");
        assertThat(BancoRequestCsv.text("Detto \"ok\"")).isEqualTo("\"Detto \"\"ok\"\"\"");
        assertThat(BancoRequestCsv.text("riga\nnuova")).isEqualTo("\"riga\nnuova\"");
        assertThat(BancoRequestCsv.text(null)).isEmpty();
    }

    @Test
    void emptyListGivesOnlyTheHeader() {
        assertThat(csv(List.of())).isEqualTo("﻿Numero;Misura;Destinatario;Arrivata il;Stato;Posizione in coda;Giorni di attesa\r\n");
    }
}
