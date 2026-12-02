package picus.communications.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.application.CommunicationService;
import picus.communications.application.CreateCommunicationCommand;
import picus.communications.application.ReadReceiptCsv;
import picus.communications.application.ReadReceiptView;
import picus.communications.domain.AudienceType;
import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.RecipientKind;
import picus.identity.api.UserRole;

/** Registro di lettura in CSV (US-14, #149): solo per il Banco, pronto per Excel, senza formule eseguibili. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:comm-receipts-csv")
@AutoConfigureMockMvc
@Transactional
class ReadReceiptCsvFlowTests {

    @Autowired MockMvc mvc;
    @Autowired CommunicationService communications;

    private UUID send() {
        return communications.createCommunication(new CreateCommunicationCommand(
            "Scadenza di dicembre", "Ricordiamo la scadenza.", AudienceType.TUTTE_LE_OPT, null, Set.of(),
            CommunicationCategory.INSTITUTIONAL, UUID.randomUUID()));
    }

    @Test
    void bancoDownloadsTheReadLogAsCsv() throws Exception {
        UUID id = send();

        byte[] body = mvc.perform(get("/banco/communications/{id}/receipts.csv", id)
                .with(user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name())))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("registro-lettura.csv")))
            .andReturn().getResponse().getContentAsByteArray();

        String csv = new String(body, StandardCharsets.UTF_8);
        assertThat(csv).startsWith("﻿Destinatario;Tipo;Aperta;Lettura confermata\r\n");
        assertThat(csv).contains("OPT Alpha;OPT;;Da confermare");
    }

    @Test
    void onlyTheBancoCanDownloadIt() throws Exception {
        UUID id = send();
        mvc.perform(get("/banco/communications/{id}/receipts.csv", id).with(user("operatore-opt").roles(UserRole.OPERATORE_OPT.name())))
            .andExpect(status().isForbidden());
        mvc.perform(get("/banco/communications/{id}/receipts.csv", UUID.randomUUID())
                .with(user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name())))
            .andExpect(status().isNotFound());
    }

    @Test
    void namesThatLookLikeFormulasAreNeutralized() {
        String csv = new String(ReadReceiptCsv.of(List.of(
            new ReadReceiptView(RecipientKind.OPT, "=HYPERLINK(\"x\")", Instant.parse("2026-12-01T09:00:00Z"), null))),
            StandardCharsets.UTF_8);

        assertThat(csv).contains("\"'=HYPERLINK(\"\"x\"\")\";OPT;01/12/2026 10:00;Da confermare");
    }
}
