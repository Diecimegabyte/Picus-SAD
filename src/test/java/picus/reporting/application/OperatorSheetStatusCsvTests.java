package picus.reporting.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** CSV dello stato delle consegne delle schede (US-33): formato di US-17, bozze senza dati, formule neutralizzate. */
class OperatorSheetStatusCsvTests {

    private static OperatorQuarterlySheetStatusRowView row(String name, SectionOneDisplayStatus status, BigDecimal hours,
                                                            Integer beneficiaries, Instant submittedAt) {
        return new OperatorQuarterlySheetStatusRowView(UUID.randomUUID(), null, "utente", name, "Interno", true, status,
                Instant.parse("2026-10-02T08:00:00Z"), submittedAt, false, hours, beneficiaries);
    }

    private static String csv(OperatorQuarterlySheetStatusRowView... rows) {
        return new String(OperatorSheetStatusCsv.of(List.of(rows)), StandardCharsets.UTF_8);
    }

    @Test
    void submittedRowsHaveDecimalCommaAndItalianTimes() {
        String out = csv(row("Mario Rossi", SectionOneDisplayStatus.SUBMITTED, new BigDecimal("40.50"), 12,
                Instant.parse("2026-10-03T16:30:00Z")));
        assertThat(out).isEqualTo("﻿Operatore;Username;Tipologia;Account attivo;Stato;Oltre scadenza;Ore;Destinatari;"
                + "Ultimo salvataggio;Data invio\r\n"
                + "Mario Rossi;utente;Interno;Sì;Inviata;No;40,50;12;02/10/2026 10:00;03/10/2026 18:30\r\n");
    }

    @Test
    void draftRowsLeaveNumbersEmpty() {
        assertThat(csv(row("Anna Bianchi", SectionOneDisplayStatus.DRAFT, null, null, null)))
                .endsWith("Anna Bianchi;utente;Interno;Sì;Bozza;No;;;02/10/2026 10:00;\r\n");
    }

    @Test
    void namesThatLookLikeFormulasAreNeutralized() {
        assertThat(csv(row("=1+1", SectionOneDisplayStatus.MISSING, null, null, null))).contains("\r\n'=1+1;utente;");
        assertThat(csv(row("@cmd", SectionOneDisplayStatus.MISSING, null, null, null))).contains("\r\n'@cmd;utente;");
    }
}
