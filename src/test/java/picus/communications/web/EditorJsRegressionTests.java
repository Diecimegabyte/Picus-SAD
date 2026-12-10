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
            HtmlPage page = client.getPage("http://localhost/banco/communications");
            client.waitForBackgroundJavaScript(500);

            page.executeJavaScript("var area = document.querySelector('.rte-area');"
                    + "area.innerHTML = '" + EDITOR_HTML.replace("'", "\\'") + "';"
                    + "area.dispatchEvent(new Event('input'));");
            String counter = page.querySelector("[data-chars]").getTextContent();

            ((HtmlInput) page.getHtmlElementById("title")).type("Editor 265");
            page.<HtmlRadioButtonInput>querySelector("input[data-audience][value='TUTTE_LE_OPT']").setChecked(true);
            // HtmlUnit raccoglie i campi prima dei listener "submit" in cattura: si lancia l'evento (lo stesso codice
            // dell'editor che in Chrome gira all'invio) e poi si invia il form.
            page.executeJavaScript("var form = document.querySelector('form.communication-form');"
                    + "form.dispatchEvent(new Event('submit', {cancelable: true}));"
                    + "form.submit();");
            client.waitForBackgroundJavaScript(1000);
            HtmlPage after = (HtmlPage) client.getCurrentWindow().getEnclosedPage();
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
