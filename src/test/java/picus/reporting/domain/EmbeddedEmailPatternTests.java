package picus.reporting.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Email nelle note della scheda operatore: vietate perché possono identificare un assistito (QS-03, #240). */
class EmbeddedEmailPatternTests {

    @ParameterizedTest
    @ValueSource(strings = {"contatto mario.rossi@example.org per info", "A@B.IT", "x_y+z%w@sub.dominio.it.",
        "anna-b@posta-certa.example.com", "Contatto: utente@dominio.xn--p1ai"})
    void emailsAreFound(String notes) {
        assertThat(OperatorSheetContent.EMBEDDED_EMAIL_PATTERN.matcher(notes).find()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"rete dei servizi del comune", "ore 10@sede", "mario@localhost", "a@b.c",
        "punto.e.virgola. tra parole"})
    void textWithoutEmailsIsAccepted(String notes) {
        assertThat(OperatorSheetContent.EMBEDDED_EMAIL_PATTERN.matcher(notes).find()).isFalse();
    }

    @Test
    void aLongDomainWithoutTopLevelPartIsRejectedQuickly() {
        String input = "a@" + "b.".repeat(25_000) + "1";

        boolean found = assertTimeoutPreemptively(Duration.ofSeconds(2),
            () -> OperatorSheetContent.EMBEDDED_EMAIL_PATTERN.matcher(input).find());

        assertThat(found).isFalse();
    }
}
