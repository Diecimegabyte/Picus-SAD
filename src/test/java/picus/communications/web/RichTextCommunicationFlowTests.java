package picus.communications.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.application.CommunicationService;
import picus.communications.application.CommunicationSummaryView;
import picus.identity.api.UserRole;

/**
 * Testo formattato delle comunicazioni dal form al destinatario (ADR-012): il server pulisce l'HTML, il destinatario
 * lo vede formattato e senza codice eseguibile, il codice fiscale è bloccato in entrambi i formati (QS-03).
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:comm-rich-text")
@AutoConfigureMockMvc
@Transactional
class RichTextCommunicationFlowTests {

    @Autowired MockMvc mvc;
    @Autowired CommunicationService communications;

    RequestPostProcessor banco() { return user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name()); }
    RequestPostProcessor optAlpha() { return user("operatore-opt").roles(UserRole.OPERATORE_OPT.name()); }

    private UUID idOf(String title) {
        return communications.listAllForBanco().stream().filter(c -> c.title().equals(title))
            .map(CommunicationSummaryView::id).findFirst().orElseThrow();
    }

    @Test
    void formattedTextIsCleanedAndShownFormattedToTheRecipient() throws Exception {
        mvc.perform(post("/banco/communications").with(banco()).with(csrf())
                .param("title", "Raccolta di dicembre")
                .param("content", "<h3>Raccolta</h3><p>Sabato <b>6 dicembre</b> <span class=\"c-arancio\">dalle 8</span>"
                    + "<script>alert(1)</script><img src=x onerror=alert(2)></p><p><a href=\"javascript:alert(3)\">qui</a></p>")
                .param("contentFormat", "HTML")
                .param("category", "INSTITUTIONAL")
                .param("audience", "TUTTE_LE_OPT"))
            .andExpect(redirectedUrl("/banco/communications"));

        UUID id = idOf("Raccolta di dicembre");
        mvc.perform(get("/communications/{id}", id).with(optAlpha()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("<h3>Raccolta</h3>")))
            .andExpect(content().string(containsString("<b>6 dicembre</b>")))
            .andExpect(content().string(containsString("<span class=\"c-arancio\">dalle 8</span>")))
            .andExpect(content().string(not(containsString("alert("))))
            .andExpect(content().string(not(containsString("javascript:"))))
            .andExpect(content().string(not(containsString("onerror"))));
        // L'anteprima dell'elenco è testo senza tag.
        mvc.perform(get("/communications").with(optAlpha()))
            .andExpect(content().string(not(containsString("&lt;h3&gt;"))));
    }

    @Test
    void plainTextStaysEscapedAsBefore() throws Exception {
        mvc.perform(post("/banco/communications").with(banco()).with(csrf())
                .param("title", "Testo semplice")
                .param("content", "Prima riga <b>non grassetto</b>")
                .param("category", "INSTITUTIONAL")
                .param("audience", "TUTTE_LE_OPT"))
            .andExpect(redirectedUrl("/banco/communications"));

        mvc.perform(get("/communications/{id}", idOf("Testo semplice")).with(optAlpha()))
            .andExpect(content().string(containsString("Prima riga &lt;b&gt;non grassetto&lt;/b&gt;")));
    }

    @Test
    void aFiscalCodeBlocksTheSendingInBothFormats() throws Exception {
        mvc.perform(post("/banco/communications").with(banco()).with(csrf())
                .param("title", "Con codice fiscale formattato")
                .param("content", "<p>Persona RSS<b>MRA</b>80A01F839X</p>")
                .param("contentFormat", "HTML")
                .param("category", "INSTITUTIONAL")
                .param("audience", "TUTTE_LE_OPT"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("sembra contenere un codice fiscale")));
        mvc.perform(post("/banco/communications").with(banco()).with(csrf())
                .param("title", "Con codice fiscale semplice")
                .param("content", "Persona RSSMRA80A01F839X")
                .param("category", "INSTITUTIONAL")
                .param("audience", "TUTTE_LE_OPT"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("sembra contenere un codice fiscale")));

        assertThat(communications.listAllForBanco()).extracting(CommunicationSummaryView::title)
            .doesNotContain("Con codice fiscale formattato", "Con codice fiscale semplice");
    }

    @Test
    void formattingWithoutTextIsRefused() throws Exception {
        mvc.perform(post("/banco/communications").with(banco()).with(csrf())
                .param("title", "Solo tag")
                .param("content", "<p><b></b><script>x</script></p>")
                .param("contentFormat", "HTML")
                .param("category", "INSTITUTIONAL")
                .param("audience", "TUTTE_LE_OPT"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Scrivi il testo della comunicazione.")));
    }

    @Test
    void theWritePageOffersTheEditorAndTheThreeTabs() throws Exception {
        mvc.perform(get("/banco/communications").with(banco()))
            .andExpect(content().string(containsString("data-editor")))
            .andExpect(content().string(containsString("name=\"contentFormat\"")))
            .andExpect(content().string(containsString("/js/editor.js")))
            .andExpect(content().string(containsString("href=\"/banco/communications\" aria-current=\"page\"")))
            .andExpect(content().string(containsString("href=\"/banco/communications/sent\"")))
            .andExpect(content().string(containsString("href=\"/banco/recipient-groups\"")));
    }
}
