package picus.communications.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import java.util.List;
import java.util.UUID;
import org.htmlunit.WebClient;
import org.htmlunit.html.HtmlInput;
import org.htmlunit.html.HtmlPage;
import org.htmlunit.html.HtmlRadioButtonInput;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.test.web.servlet.htmlunit.MockMvcWebClientBuilder;
import org.springframework.web.context.WebApplicationContext;
import picus.communications.application.BancoCommunicationDetailView;
import picus.communications.application.CommunicationService;
import picus.communications.application.CommunicationSummaryView;
import picus.communications.domain.Communication;
import picus.communications.domain.ContentFormat;
import picus.identity.api.UserRole;

/**
 * Regressione di {@code static/js/editor.js} eseguito davvero nel browser HtmlUnit (#265): il contatore conta come il
 * server, e i colori scritti dall'editor come style inline arrivano al server come classi della tavolozza.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:editor-regression")
class EditorJsRegressionTests {

    /** HTML come lo scrive execCommand con styleWithCSS: elenco, colore, evidenziato, entrambi, e font legacy. */
    private static final String EDITOR_HTML = "<ul><li>Prima voce</li><li>Seconda voce</li><li>Terza voce</li></ul>"
            + "<p>Testo <span style=\"color: rgb(166, 33, 26);\">rosso</span>,"
            + " <span style=\"background-color: rgb(255, 241, 184);\">evidenziato</span>,"
            + " <span style=\"color: rgb(31, 92, 138); background-color: rgb(255, 241, 184);\">tutti e due</span>"
            + " &amp; <font color=\"#5b4b8a\">viola</font></p>"
            + "<p>Fine&nbsp;testo</p>";

    @Autowired
    WebApplicationContext context;

    @Autowired
    CommunicationService communications;

    @Test
    void theCounterMatchesTheServerAndColorsReachTheServer() throws Exception {
        authenticate("operatore-banco", UserRole.OPERATORE_BANCO);
        try (WebClient client = buildWebClient()) {
            HtmlPage page = openEditor(client, EDITOR_HTML);
            String counter = counterOf(page);

            HtmlPage after = submit(client, page, "Editor 265");
            assertThat(after.querySelectorAll("p.error")).isEmpty();

            String stored = storedContent("Editor 265");

            // Colori della tavolozza come classi; colore ed evidenziato insieme diventano due span annidati.
            assertThat(stored)
                    .contains("<span class=\"c-rosso\">rosso</span>")
                    .contains("<span class=\"evidenziato\">evidenziato</span>")
                    .contains("<span class=\"c-blu\"><span class=\"evidenziato\">tutti e due</span></span>")
                    .contains("<span class=\"c-viola\">viola</span>")
                    .doesNotContain("style=");

            // Il contatore mostra la stessa lunghezza che il server controlla (elenchi con "• " e a capo).
            String serverText = Communication.plainTextOf(stored, ContentFormat.HTML);
            assertThat(serverText).contains("• Prima voce\n• Seconda voce");
            assertThat(counter).isEqualTo(serverText.length() + " caratteri");
        } finally {
            TestSecurityContextHolder.clearContext();
        }
    }

    @Test
    void atTheLimitWithEmojiTheCounterAndTheServerAgree() throws Exception {
        String smile = new String(Character.toChars(0x1F642));
        // 9.998 lettere e un'emoji (2 unità UTF-16, come String.length in Java): esattamente 10.000 caratteri.
        String atLimit = "<p>" + "a".repeat(9_998) + smile + "</p>";
        String overLimit = "<p>" + "a".repeat(9_999) + smile + "</p>";
        authenticate("operatore-banco", UserRole.OPERATORE_BANCO);
        try (WebClient client = buildWebClient()) {
            HtmlPage page = openEditor(client, atLimit);
            assertThat(counterOf(page)).isEqualTo("10000 caratteri");
            assertThat(submit(client, page, "Limite 265").querySelectorAll("p.error")).isEmpty();
            String stored = storedContent("Limite 265");
            assertThat(stored).contains("&#x1f642;");
            assertThat(Communication.plainTextOf(stored, ContentFormat.HTML)).hasSize(10_000);

            page = openEditor(client, overLimit);
            assertThat(counterOf(page)).isEqualTo("10001 caratteri");
            HtmlPage rejected = submit(client, page, "Oltre 265");
            assertThat(rejected.querySelector("p.error").getTextContent()).contains("troppo lungo");
        } finally {
            TestSecurityContextHolder.clearContext();
        }
    }

    @Test
    void colorStylesInTheAreaBecomePaletteClassesInBothBranchesThatMoveNodes() throws Exception {
        authenticate("operatore-banco", UserRole.OPERATORE_BANCO);
        try (WebClient client = buildWebClient()) {
            // I due rami che spostano i nodi: span con colore ed evidenziato insieme, e font legacy. HtmlUnit non
            // applica ai Range le regole DOM sui nodi spostati: il ripristino della selezione è provato in Chromium.
            assertThat(convertedArea(client, "<p>A <span style=\"color: rgb(166, 33, 26); "
                    + "background-color: rgb(255, 241, 184);\">parola importante</span> qui</p>", "span"))
                    .isEqualTo("<p>A <span class=\"c-rosso\"><span class=\"evidenziato\">parola importante</span></span> qui</p>");
            assertThat(convertedArea(client, "<p>A <font color=\"#1f5c8a\">altro testo</font> qui</p>", "font"))
                    .isEqualTo("<p>A <span class=\"c-blu\">altro testo</span> qui</p>");
        } finally {
            TestSecurityContextHolder.clearContext();
        }
    }

    /**
     * Seleziona il testo dentro {@code tag} e clicca «Evidenzia», che fa girare la conversione su tutta l'area (in
     * HtmlUnit execCommand non cambia il DOM). Restituisce l'HTML dell'area.
     */
    private String convertedArea(WebClient client, String html, String tag) throws Exception {
        HtmlPage page = openEditor(client, html);
        page.executeJavaScript("(function () {"
                + "var node = document.querySelector('.rte-area ' + '" + tag + "').firstChild;"
                + "var range = document.createRange(); range.setStart(node, 0); range.setEnd(node, node.length);"
                + "getSelection().removeAllRanges(); getSelection().addRange(range);"
                + "document.querySelector('.rte-bar [data-cmd=hiliteColor]').click();"
                + "})()");
        return page.executeJavaScript("document.querySelector('.rte-area').innerHTML").getJavaScriptResult().toString();
    }

    @Test
    void aTrailingNarrowNoBreakSpaceCountsOnBothSidesAtTheLimit() throws Exception {
        // U+202F: il trim di JavaScript lo toglie, String.trim di Java no. Il contatore deve contarlo come il server.
        String atLimit = "<p>" + "a".repeat(9_999) + "\u202f</p>";
        String overLimit = "<p>" + "a".repeat(10_000) + "\u202f</p>";
        authenticate("operatore-banco", UserRole.OPERATORE_BANCO);
        try (WebClient client = buildWebClient()) {
            HtmlPage page = openEditor(client, atLimit);
            assertThat(counterOf(page)).isEqualTo("10000 caratteri");
            assertThat(submit(client, page, "Spazio 265").querySelectorAll("p.error")).isEmpty();
            assertThat(Communication.plainTextOf(storedContent("Spazio 265"), ContentFormat.HTML)).hasSize(10_000);

            page = openEditor(client, overLimit);
            assertThat(counterOf(page)).isEqualTo("10001 caratteri");
            assertThat(submit(client, page, "Spazio oltre 265").querySelector("p.error").getTextContent())
                    .contains("troppo lungo");
        } finally {
            TestSecurityContextHolder.clearContext();
        }
    }

    @Test
    void aSelectionAnchoredInTheParentCoversEveryChildOfARemovedSpan() throws Exception {
        authenticate("operatore-banco", UserRole.OPERATORE_BANCO);
        try (WebClient client = buildWebClient()) {
            // Lo span ha un colore fuori tavolozza: viene tolto e al suo posto entrano i suoi due figli.
            HtmlPage page = openEditor(client,
                    "<p>A <span style=\"color: rgb(1, 2, 3);\">uno <b>due</b></span> qui</p>");
            Object selected = page.executeJavaScript("(function () {"
                    + "var p = document.querySelector('.rte-area p');"
                    + "var range = document.createRange(); range.setStart(p, 1); range.setEnd(p, 2);"
                    + "getSelection().removeAllRanges(); getSelection().addRange(range);"
                    + "document.querySelector('.rte-bar [data-cmd=hiliteColor]').click();"
                    + "var r = getSelection().getRangeAt(0);"
                    + "return r.startOffset + '-' + r.endOffset + ' ' + p.innerHTML;"
                    + "})()").getJavaScriptResult();
            assertThat(selected).hasToString("1-3 A uno <b>due</b> qui");
        } finally {
            TestSecurityContextHolder.clearContext();
        }
    }

    private HtmlPage openEditor(WebClient client, String html) throws Exception {
        HtmlPage page = client.getPage("http://localhost/banco/communications");
        client.waitForBackgroundJavaScript(500);
        page.executeJavaScript("var area = document.querySelector('.rte-area');"
                + "area.innerHTML = '" + html.replace("'", "\\'") + "';"
                + "area.dispatchEvent(new Event('input'));");
        return page;
    }

    private static String counterOf(HtmlPage page) {
        return page.querySelector("[data-chars]").getTextContent();
    }

    /**
     * HtmlUnit raccoglie i campi prima dei listener "submit" in cattura: si lancia l'evento (lo stesso codice
     * dell'editor che in Chrome gira all'invio) e poi si invia il form.
     */
    private static HtmlPage submit(WebClient client, HtmlPage page, String title) throws Exception {
        ((HtmlInput) page.getHtmlElementById("title")).type(title);
        page.<HtmlRadioButtonInput>querySelector("input[data-audience][value='TUTTE_LE_OPT']").setChecked(true);
        page.executeJavaScript("var form = document.querySelector('form.communication-form');"
                + "form.dispatchEvent(new Event('submit', {cancelable: true}));"
                + "form.submit();");
        client.waitForBackgroundJavaScript(1000);
        return (HtmlPage) client.getCurrentWindow().getEnclosedPage();
    }

    private String storedContent(String title) {
        UUID id = communications.listAllForBanco().stream().filter(c -> c.title().equals(title))
                .map(CommunicationSummaryView::id).findFirst().orElseThrow();
        return communications.detailForBanco(id).map(BancoCommunicationDetailView::content).orElseThrow();
    }

    private WebClient buildWebClient() {
        WebClient client = MockMvcWebClientBuilder.webAppContextSetup(context, springSecurity()).build();
        client.getOptions().setJavaScriptEnabled(true);
        client.getOptions().setCssEnabled(false);
        client.getOptions().setThrowExceptionOnScriptError(true);
        return client;
    }

    private static void authenticate(String username, UserRole role) {
        TestSecurityContextHolder.setAuthentication(new UsernamePasswordAuthenticationToken(
                username, "x", List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));
    }
}
