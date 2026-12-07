package picus.shell.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Nessuna pagina carica risorse da altri domini (#172): l'unico cookie resta {@code JSESSIONID} e l'informativa in
 * {@code /privacy} resta vera. Chi aggiunge una risorsa esterna aggiorna l'informativa (CONTRIBUTING.md).
 */
class NoExternalResourcesTests {

    // Risorse caricate dal browser: src, srcset (anche non come primo candidato), poster, data, <link href> e url() nei CSS.
    // Un normale <a href> verso un altro sito è un collegamento, non una risorsa caricata, e resta consentito.
    private static final Pattern EXTERNAL = Pattern.compile(
            "(?:\\b(?:src|poster|data)\\s*=\\s*[\"']?(?:@\\{)?"
                    + "|\\bsrcset\\s*=\\s*[\"'][^\"']*?"
                    + "|<link\\b[^>]*?\\bhref\\s*=\\s*[\"']?(?:@\\{)?"
                    + "|url\\(\\s*[\"']?)(?:https?:)?//", Pattern.CASE_INSENSITIVE);

    @Test
    void templatesAndStylesheetsDoNotLoadExternalResources() throws IOException {
        List<String> violations = new ArrayList<>();
        violations.addAll(scan(Path.of("src/main/resources/templates")));
        violations.addAll(scan(Path.of("src/main/resources/static/css")));
        assertThat(violations).as("Risorse esterne: aggiornare /privacy e CONTRIBUTING.md prima di aggiungerle").isEmpty();
    }

    @Test
    void patternRecognisesExternalReferencesButNotLocalOnes() {
        assertThat(EXTERNAL.matcher("<script src=\"https://cdn.example/x.js\">").find()).isTrue();
        assertThat(EXTERNAL.matcher("<link href='//fonts.example/f.css'>").find()).isTrue();
        assertThat(EXTERNAL.matcher("<link rel=\"stylesheet\" th:href=\"@{https://fonts.example/f.css}\">").find())
                .isTrue();
        assertThat(EXTERNAL.matcher("src: url(\"http://fonts.example/f.woff2\")").find()).isTrue();
        assertThat(EXTERNAL.matcher("<link th:href=\"@{/css/picus.css}\">").find()).isFalse();
        assertThat(EXTERNAL.matcher("<html xmlns:th=\"http://www.thymeleaf.org\">").find()).isFalse();
    }

    @Test
    void navigationLinksToOtherSitesAreAllowed() {
        assertThat(EXTERNAL.matcher("<a href=\"https://www.garanteprivacy.it/\">Garante</a>").find()).isFalse();
        assertThat(EXTERNAL.matcher("<a th:href=\"@{https://example.org}\">").find()).isFalse();
    }

    @Test
    void tagsSplitAcrossLinesAreChecked() {
        assertThat(EXTERNAL.matcher("<link rel=\"stylesheet\"\n      href=\"https://fonts.example/f.css\">").find()).isTrue();
        assertThat(EXTERNAL.matcher("<img alt=\"x\"\n     src=\"https://cdn.example/x.png\">").find()).isTrue();
    }

    @Test
    void srcsetIsCheckedForEveryCandidate() {
        assertThat(EXTERNAL.matcher("<img srcset=\"https://cdn.example/x.png 2x\">").find()).isTrue();
        assertThat(EXTERNAL.matcher("<img srcset=\"/img/x.png 1x, https://cdn.example/x.png 2x\">").find()).isTrue();
        assertThat(EXTERNAL.matcher("<img srcset=\"/img/x.png 1x, /img/x@2.png 2x\">").find()).isFalse();
    }

    private static List<String> scan(Path root) throws IOException {
        List<String> violations = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                // Tutto il file insieme, così anche un tag spezzato su più righe viene controllato.
                String content = Files.readString(file, StandardCharsets.UTF_8);
                Matcher matcher = EXTERNAL.matcher(content);
                while (matcher.find()) {
                    long line = content.substring(0, matcher.start()).chars().filter(c -> c == '\n').count() + 1;
                    violations.add(root.relativize(file) + ":" + line + " " + matcher.group().trim());
                }
            }
        }
        return violations;
    }
}
