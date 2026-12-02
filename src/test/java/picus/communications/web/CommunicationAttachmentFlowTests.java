package picus.communications.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.api.RecipientGroupQueryService;
import picus.communications.api.RecipientGroupSummaryView;
import picus.communications.application.CommunicationService;
import picus.communications.application.CommunicationSummaryView;
import picus.identity.api.UserRole;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:comm-attachments-flow")
@AutoConfigureMockMvc
@Transactional
class CommunicationAttachmentFlowTests {

    private static final UUID OPT_ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID SAN_VITO = UUID.fromString("a0000000-0000-4000-8000-000000000002");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CommunicationService communications;

    @Autowired
    private RecipientGroupQueryService groups;

    private RequestPostProcessor banco() {
        return user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name());
    }

    private RequestPostProcessor optAlpha() {
        return user("operatore-opt").roles(UserRole.OPERATORE_OPT.name());
    }

    private RequestPostProcessor optBeta() {
        return user("operatore-opt-2").roles(UserRole.OPERATORE_OPT.name());
    }

    private RequestPostProcessor admin() {
        return user("amministratore-account").roles(UserRole.AMMINISTRATORE_ACCOUNT.name());
    }

    private UUID groupId(String name) {
        return groups.findAllGroups().stream()
                .filter(g -> g.name().equals(name))
                .map(RecipientGroupSummaryView::id)
                .findFirst()
                .orElseThrow();
    }

    @Test
    void anonymousUserIsRedirectedToLoginOnAttachmentDownload() throws Exception {
        UUID commId = UUID.randomUUID();
        UUID attId = UUID.randomUUID();

        mvc.perform(get("/communications/{commId}/attachments/{attId}", commId, attId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        mvc.perform(get("/banco/communications/{commId}/attachments/{attId}", commId, attId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void bancoUploadsMultipleDocumentsAndOnlyAuthorizedUsersCanDownload() throws Exception {
        byte[] pdfBytes = "%PDF-1.7\ncircolare-ministeriale".getBytes(StandardCharsets.UTF_8);
        byte[] xlsxBytes = new byte[] {0x50, 0x4B, 0x03, 0x04, 0x14, 0x00};

        MockMultipartFile pdfFile = new MockMultipartFile(
                "attachments", "circolare-2026.pdf", "application/pdf", pdfBytes);
        MockMultipartFile xlsxFile = new MockMultipartFile(
                "attachments", "modulo-rendiconto.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", xlsxBytes);

        mvc.perform(multipart("/banco/communications")
                        .file(pdfFile)
                        .file(xlsxFile)
                        .with(banco())
                        .with(csrf())
                        .param("title", "Circolare con modulistica")
                        .param("content", "Scaricare i due allegati.")
                        .param("category", "INSTITUTIONAL")
                        .param("audience", "GRUPPO")
                        .param("groupId", groupId("Parrocchie").toString())
                        .param("excludedIds", SAN_VITO.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/banco/communications"))
                .andExpect(flash().attribute("success", containsString("Circolare con modulistica")));

        CommunicationSummaryView created = communications.listForOrganization(OPT_ALPHA).stream()
                .filter(c -> c.title().equals("Circolare con modulistica"))
                .findFirst()
                .orElseThrow();

        UUID commId = created.id();
        assertThat(created.attachments()).hasSize(2);
        UUID pdfId = created.attachments().stream()
                .filter(a -> a.fileName().equals("circolare-2026.pdf"))
                .findFirst()
                .orElseThrow()
                .id();
        UUID xlsxId = created.attachments().stream()
                .filter(a -> a.fileName().equals("modulo-rendiconto.xlsx"))
                .findFirst()
                .orElseThrow()
                .id();

        // Banco vede i link degli allegati nello storico e può scaricarli dal proprio endpoint
        mvc.perform(get("/banco/communications/sent").with(banco()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("circolare-2026.pdf")))
                .andExpect(content().string(containsString("modulo-rendiconto.xlsx")))
                .andExpect(content().string(containsString("/banco/communications/" + commId + "/attachments/" + pdfId)));

        mvc.perform(get("/banco/communications/{commId}/attachments/{attId}", commId, pdfId).with(banco()))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Disposition", containsString("circolare-2026.pdf")))
                .andExpect(content().bytes(pdfBytes));

        // OPT Alpha (destinataria) vede la comunicazione con il numero di allegati in /communications,
        // gli allegati nel dettaglio, e scarica entrambi i file
        mvc.perform(get("/communications").with(optAlpha()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Circolare con modulistica")))
                .andExpect(content().string(containsString("2 allegati")));
        mvc.perform(get("/communications/{commId}", commId).with(optAlpha()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("circolare-2026.pdf")))
                .andExpect(content().string(containsString("/communications/" + commId + "/attachments/" + pdfId)));

        mvc.perform(get("/communications/{commId}/attachments/{attId}", commId, pdfId).with(optAlpha()))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Disposition", containsString("circolare-2026.pdf")))
                .andExpect(content().contentType("application/pdf"))
                .andExpect(content().bytes(pdfBytes));

        mvc.perform(get("/communications/{commId}/attachments/{attId}", commId, xlsxId).with(optAlpha()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("modulo-rendiconto.xlsx")))
                .andExpect(content().bytes(xlsxBytes));

        // OPT Alpha con communicationId errato riceve 404 uniforme (ADR-010 §6)
        mvc.perform(get("/communications/{commId}/attachments/{attId}", UUID.randomUUID(), pdfId).with(optAlpha()))
                .andExpect(status().isNotFound());

        // OPT Beta (non fa parte del gruppo Parrocchie) riceve 404 uniforme
        mvc.perform(get("/communications/{commId}/attachments/{attId}", commId, pdfId).with(optBeta()))
                .andExpect(status().isNotFound());

        // Controlli per ruolo: OPT non accede all'endpoint Banco, Banco/Admin non accedono a quello destinatari
        mvc.perform(get("/banco/communications/{commId}/attachments/{attId}", commId, pdfId).with(optAlpha()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/communications/{commId}/attachments/{attId}", commId, pdfId).with(banco()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/communications/{commId}/attachments/{attId}", commId, pdfId).with(admin()))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidAttachmentRejectsFormAndDoesNotSaveCommunication() throws Exception {
        MockMultipartFile invalidFile = new MockMultipartFile(
                "attachments", "programma.exe", "application/octet-stream", "MZ-fake".getBytes(StandardCharsets.UTF_8));

        mvc.perform(multipart("/banco/communications")
                        .file(invalidFile)
                        .with(banco())
                        .with(csrf())
                        .param("title", "Comunicazione fallita")
                        .param("content", "Testo")
                        .param("category", "INSTITUTIONAL")
                        .param("audience", "TUTTE_LE_OPT"))
                .andExpect(status().isOk())
                .andExpect(view().name("communications/banco-list"))
                .andExpect(model().attributeHasErrors("form"))
                .andExpect(content().string(containsString("PDF, DOCX, XLSX")));

        assertThat(communications.listAllForBanco())
                .extracting(CommunicationSummaryView::title)
                .doesNotContain("Comunicazione fallita");
    }

    @Test
    void aReplacedAttachmentWithAnIdAlreadyUsedIsAConflictThatAsksToReselectFiles() throws Exception {
        UUID sendId = UUID.randomUUID();
        mvc.perform(multipart("/banco/communications")
                        .file(new MockMultipartFile("attachments", "circolare.pdf", "application/pdf",
                                "%PDF-1.7 prima".getBytes(StandardCharsets.UTF_8)))
                        .with(banco()).with(csrf())
                        .param("title", "Circolare sostituita").param("content", "Testo.")
                        .param("category", "INSTITUTIONAL").param("audience", "TUTTE_LE_OPT")
                        .param("communicationId", sendId.toString()))
                .andExpect(redirectedUrl("/banco/communications"));

        // Stesso id, testo e destinatari: cambia solo il contenuto del PDF.
        mvc.perform(multipart("/banco/communications")
                        .file(new MockMultipartFile("attachments", "circolare.pdf", "application/pdf",
                                "%PDF-1.7 seconda".getBytes(StandardCharsets.UTF_8)))
                        .with(banco()).with(csrf())
                        .param("title", "Circolare sostituita").param("content", "Testo.")
                        .param("category", "INSTITUTIONAL").param("audience", "TUTTE_LE_OPT")
                        .param("communicationId", sendId.toString()))
                .andExpect(status().isOk())
                .andExpect(flash().attributeCount(0))
                .andExpect(content().string(containsString("risulta già inviata con dati diversi")))
                .andExpect(content().string(containsString("seleziona di nuovo gli allegati")));

        assertThat(communications.listForOrganization(OPT_ALPHA).stream()
                .filter(c -> c.title().equals("Circolare sostituita"))).hasSize(1);
    }
}