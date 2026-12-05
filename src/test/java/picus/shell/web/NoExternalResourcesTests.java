package picus.shell.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Nessuna pagina carica risorse da altri domini (#172): l'unico cookie resta {@code JSESSIONID} e l'informativa in
 * {@code /privacy} resta vera. Chi aggiunge una risorsa esterna aggiorna l'informativa (CONTRIBUTING.md).
 */
class NoExternalResourcesTests {

    private static final Pattern EXTERNAL = Pattern.compile(
            "(?:\\b(?:src|href)\\s*=\\s*[\"']?(?:@\\{)?|url\\(\\s*[\"']?)(?:https?:)?//", Pattern.CASE_INSENSITIVE);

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
        assertThat(EXTERNAL.matcher("<a th:href=\"@{https://example.org}\">").find()).isTrue();
        assertThat(EXTERNAL.matcher("src: url(\"http://fonts.example/f.woff2\")").find()).isTrue();
        assertThat(EXTERNAL.matcher("<link th:href=\"@{/css/picus.css}\">").find()).isFalse();
        assertThat(EXTERNAL.matcher("<html xmlns:th=\"http://www.thymeleaf.org\">").find()).isFalse();
    }

    private static List<String> scan(Path root) throws IOException {
        List<String> violations = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
                for (int i = 0; i < lines.size(); i++) {
                    if (EXTERNAL.matcher(lines.get(i)).find()) {
                        violations.add(root.relativize(file) + ":" + (i + 1) + " " + lines.get(i).trim());
                    }
                }
            }
        }
        return violations;
    }
}
