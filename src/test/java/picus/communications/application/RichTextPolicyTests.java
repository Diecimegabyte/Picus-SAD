package picus.communications.application;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import picus.communications.domain.Communication;
import picus.communications.domain.ContentFormat;

/** Lista chiusa di tag del testo formattato (ADR-012, punto 1) e testo senza tag per anteprime e codice fiscale. */
class RichTextPolicyTests {

    @Test
    void allowedFormattingSurvives() {
        String html = "<h3>Titolo</h3><p>Sabato <b>6 dicembre</b>, <i>dalle 8</i> <u>alle 18</u> <s>chiuso</s>.</p>"
            + "<ul><li>bolle</li></ul><ol><li>uno</li></ol>";

        assertThat(RichTextPolicy.sanitize(html)).isEqualTo(html);
    }

    @Test
    void scriptsEventsStylesAndFramesAreRemovedButTheTextStays() {
        String clean = RichTextPolicy.sanitize("<p onclick=\"rubaDati()\" style=\"color:red\">Ciao<script>alert(1)</script>"
            + "<img src=x onerror=alert(2)><iframe src=\"https://altro.example\"></iframe><form><input></form></p>");

        assertThat(clean).isEqualTo("<p>Ciao</p>");
    }

    @Test
    void onlyHttpsLinksAreKeptAndTheyCannotOpenThePageThatLinksThem() {
        assertThat(RichTextPolicy.sanitize("<a href=\"javascript:alert(1)\">clic</a>")).isEqualTo("clic");
        assertThat(RichTextPolicy.sanitize("<a href=\"http://insicuro.example\">clic</a>")).isEqualTo("clic");
        assertThat(RichTextPolicy.sanitize("<a href=\"data:text/html,x\">clic</a>")).isEqualTo("clic");
        assertThat(RichTextPolicy.sanitize("<a href=\"https://bancoalimentare.example\">sito</a>"))
            .contains("href=\"https://bancoalimentare.example\"")
            .contains("noopener").contains("noreferrer");
    }

    @Test
    void onlyPaletteColoursArePossible() {
        assertThat(RichTextPolicy.sanitize("<span class=\"c-oliva\">verde</span>")).isEqualTo("<span class=\"c-oliva\">verde</span>");
        assertThat(RichTextPolicy.sanitize("<span class=\"evidenziato\">evidenza</span>")).contains("class=\"evidenziato\"");
        assertThat(RichTextPolicy.sanitize("<span class=\"nascosto\" style=\"color:#fff\">bianco</span>")).doesNotContain("class").doesNotContain("style");
        assertThat(RichTextPolicy.sanitize("<font color=\"#FFFFFF\">bianco</font>")).isEqualTo("bianco");
    }

    @Test
    void plainTextDropsTagsAndKeepsBlocksOnSeparateLines() {
        String text = Communication.plainTextOf("<h3>Titolo</h3><p>Uno &amp; due</p><ul><li>bolle</li></ul>", ContentFormat.HTML);

        assertThat(text).isEqualTo("Titolo\nUno & due\n• bolle");
    }

    @Test
    void entitiesWrittenByTheSanitizerCountAsTheCharacterTheyStandFor() {
        String smile = new String(Character.toChars(0x1F642));
        String sanitized = RichTextPolicy.sanitize("<p>Ciao " + smile + " a@b = 1+1</p>");
        // Il sanitizzatore scrive l'emoji come entità numerica: il testo semplice torna al carattere (#265).
        assertThat(sanitized).contains("&#x1f642;");

        String text = Communication.plainTextOf(sanitized, ContentFormat.HTML);

        assertThat(text).isEqualTo("Ciao " + smile + " a@b = 1+1").hasSize(17);
    }

    @Test
    void entitiesAreDecodedOnceLikeInTheBrowser() {
        assertThat(Communication.plainTextOf("<p>&amp;#64; &amp;amp; &#38;lt; &#xD800; &#0;</p>", ContentFormat.HTML))
            .isEqualTo("&#64; &amp; &lt; &#xD800; &#0;");
    }

    @Test
    void aFiscalCodeSplitByTagsIsStillVisibleInThePlainText() {
        String text = Communication.plainTextOf(RichTextPolicy.sanitize("<p>RSS<b>MRA</b>80A01F839X</p>"), ContentFormat.HTML);

        assertThat(text).isEqualTo("RSSMRA80A01F839X");
    }

    @Test
    void noscriptAndStylePayloadsFromCve202566021AreStripped() {
        String noscriptPayload = RichTextPolicy.sanitize("<noscript><style></noscript><script>alert(1)</script>");
        String stylePayload = RichTextPolicy.sanitize("<p><style></p><script>alert(1)</script>");

        assertThat(noscriptPayload).doesNotContain("noscript", "style", "script", "alert(1)");
        assertThat(stylePayload).doesNotContain("style", "script", "alert(1)");
    }
}
