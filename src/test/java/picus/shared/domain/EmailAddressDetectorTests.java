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
    @ValueSource(strings = {"contatto!@example.org", "contatto=@example.org", "a#b$c%d&e'f*g@example.org",
        "x/y?z^w`v@example.org", "{pratica}|ufficio~@example.org", "Scrivere a contatto!@example.org per info"})
    void allUnquotedLocalPartCharactersOfRfc5322AreFound(String notes) {
        // RFC 5322, 3.2.3: atext = ALPHA / DIGIT / ! # $ % & ' * + - / = ? ^ _ ` { | } ~
        assertThat(EmailAddressDetector.containsEmailAddress(notes)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "\"nome cognome\"@example.org",
        "Recapito \"nome cognome\"@example.org per info",
        "Recapito: \"\"@example.org",                        // parte locale tra virgolette vuota
        "Recapito: \"mario \\\"il rosso\\\"\"@example.org",   // virgolette precedute da \ dentro la parte locale
        "Recapito: \"a\\\\\"@example.org",                    // \ preceduto da \: la virgoletta chiude
        "Recapito: \"niccolò bianchi\"@caffè.example",       // parte locale UTF-8 (RFC 6531) e dominio Unicode
        "Recapito: \"nome cognome\"＠example．org",          // forme a larghezza piena (NFKC)
        "Misura 5\" e recapito \"nome\"@example.org"          // la virgoletta di apertura è la più vicina
    })
    void quotedLocalPartsAreFound(String notes) {
        // RFC 5322, 3.4.1: local-part = dot-atom / quoted-string
        assertThat(EmailAddressDetector.containsEmailAddress(notes)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "ha detto \"va bene\" @ sportello",                   // spazio prima della @
        "ha detto \"va bene\"@sede",                          // dominio senza etichetta finale
        "Testo \"citato\" e poi a@b",
        "nota \\\"citata\"@example.org",                      // la virgoletta di apertura è preceduta da \
        "Recapito: \"mario\\\"@example.org",                  // virgoletta di chiusura preceduta da \
        "riga \"uno\ndue\"@example.org"                       // a capo tra le virgolette
    })
    void quotedTextWithoutAnEmailIsAccepted(String notes) {
        assertThat(EmailAddressDetector.containsEmailAddress(notes)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    void manyQuotesOrBackslashesAreRejectedQuickly(int shape) {
        String input = switch (shape) {
            case 1 -> "\"@".repeat(50_000);
            case 2 -> "\"" + "a\\\"@".repeat(50_000);
            default -> "\"" + "x".repeat(200_000) + "\"@b." + "\\".repeat(1_000) + "1";
        };

        boolean found = assertTimeoutPreemptively(Duration.ofSeconds(2),
            () -> EmailAddressDetector.containsEmailAddress(input));

        assertThat(found).isFalse();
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
    @ValueSource(strings = {
        "Recapito info@caffè.example。2 persone in attesa",   // 。 chiude la frase dopo un indirizzo completo
        "Recapito info@caffè.example｡2 persone in attesa",   // stessa cosa con il punto ideografico a mezza larghezza
        "Recapito info@caffe.it.2 persone in attesa",        // stessa cosa con il punto normale
        "Recapito info@caffè。example。2 persone",            // 。 separa le etichette e poi chiude la frase
        "Recapito info@xn--caff-8oa.example.3"               // Punycode seguito da un numero
    })
    void anAddressFollowedByAFullStopAndTextWithoutSpaceIsFound(String notes) {
        assertThat(EmailAddressDetector.containsEmailAddress(notes)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"orario 9·12 e 15·18", "punto. ideografico。 nel testo", "ore 10＠sede", "a@b.c1",
        "riferimento a@b.12。3"})
    void equivalentCharactersWithoutAnEmailAreAccepted(String notes) {
        assertThat(EmailAddressDetector.containsEmailAddress(notes)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    void manyAtSignsOrAVeryLongLabelAreRejectedQuickly(int shape) {
        String input = switch (shape) {
            case 1 -> "a@".repeat(50_000);
            case 2 -> "a@b." + "c".repeat(200_000) + "1";
            default -> "a@b" + "。1".repeat(50_000);
        };

        boolean found = assertTimeoutPreemptively(Duration.ofSeconds(2),
            () -> EmailAddressDetector.containsEmailAddress(input));

        assertThat(found).isFalse();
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
