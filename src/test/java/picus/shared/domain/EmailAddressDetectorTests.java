package picus.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Email nelle note della scheda operatore e delle richieste: vietate perché possono identificare un assistito (QS-03, #240, #174). */
class EmailAddressDetectorTests {

    @ParameterizedTest
    @ValueSource(strings = {"contatto mario.rossi@example.org per info", "A@B.IT", "x_y+z%w@sub.dominio.it.",
        "anna-b@posta-certa.example.com", "Contatto: utente@dominio.xn--p1ai"})
    void emailsAreFound(String notes) {
        assertThat(EmailAddressDetector.containsEmailAddress(notes)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Recapito: info@caffè.example", "info@xn--caff-8oa.example", "scrivere a niccolò@città.it",
        "posta: utente@пример.рф", "contatto@münchen.de."})
    void internationalizedDomainsAreFoundInUnicodeAndPunycodeForm(String notes) {
        assertThat(EmailAddressDetector.containsEmailAddress(notes)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "Recapito: info@col·legi.example",           // punto mediano catalano (RFC 5892, CONTEXTO)
        "Recapito: info@xn--collegi-xma.example",    // stesso dominio in Punycode
        "Recapito: info@caffè。example",             // punto ideografico come separatore (RFC 3490)
        "Recapito: info＠caffè．example",            // chiocciola e punto a larghezza piena (NFKC)
        "Recapito: info@caffè.example",        // è scomposta in e + accento combinante
        "Recapito: info@ab‍c.example"           // zero width joiner (RFC 5892, CONTEXTJ)
    })
    void equivalentRepresentationsOfInternationalizedDomainsAreFound(String notes) {
        assertThat(EmailAddressDetector.containsEmailAddress(notes)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"orario 9·12 e 15·18", "punto. ideografico。 nel testo", "ore 10＠sede"})
    void equivalentCharactersWithoutAnEmailAreAccepted(String notes) {
        assertThat(EmailAddressDetector.containsEmailAddress(notes)).isFalse();
    }

    @Test
    void aLongUnicodeDomainWithoutTopLevelPartIsRejectedQuickly() {
        String input = "à@" + "è.".repeat(25_000) + "1";

        boolean found = assertTimeoutPreemptively(Duration.ofSeconds(2),
            () -> EmailAddressDetector.containsEmailAddress(input));

        assertThat(found).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"rete dei servizi del comune", "ore 10@sede", "mario@localhost", "a@b.c",
        "punto.e.virgola. tra parole"})
    void textWithoutEmailsIsAccepted(String notes) {
        assertThat(EmailAddressDetector.containsEmailAddress(notes)).isFalse();
    }

    @Test
    void aLongDomainWithoutTopLevelPartIsRejectedQuickly() {
        String input = "a@" + "b.".repeat(25_000) + "1";

        boolean found = assertTimeoutPreemptively(Duration.ofSeconds(2),
            () -> EmailAddressDetector.containsEmailAddress(input));

        assertThat(found).isFalse();
    }
}
