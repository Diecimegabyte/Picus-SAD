package picus.communications.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Oggetto della comunicazione con un possibile contatto: l'email di avviso non lo riporta (QS-03, #240). */
class PossibleContactPatternTests {

    @ParameterizedTest
    @ValueSource(strings = {"scrivi a mario@example.org", "chiama 333 1234567", "tel. +39 081-123.45.67",
        "(081) 1234567", "numero 1234567"})
    void contactsAreFound(String title) {
        assertThat(CommunicationService.POSSIBLE_CONTACT.matcher(title).find()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Distribuzione di sabato 6 dicembre", "Turno delle 9", "Codice 123456",
        "Anno 2026, mese 12"})
    void ordinaryTitlesAreNotContacts(String title) {
        assertThat(CommunicationService.POSSIBLE_CONTACT.matcher(title).find()).isFalse();
    }

    @Test
    void aLongRunOfDigitsAndSeparatorsDoesNotOverflowTheStack() {
        String input = "1 ".repeat(50_000);

        boolean found = assertTimeoutPreemptively(Duration.ofSeconds(2),
            () -> CommunicationService.POSSIBLE_CONTACT.matcher(input).find());

        assertThat(found).isTrue();
    }
}
