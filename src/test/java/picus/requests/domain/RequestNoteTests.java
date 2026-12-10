package picus.requests.domain;

import static org.assertj.core.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class RequestNoteTests {
    @ParameterizedTest
    @ValueSource(strings = {
            "RSSMRA85T10A562S",
            "CF RSSMRA85T10A562S",
            "codice: RSSMRA85T10A562S",
            "rssmra85t10a562s CF",
            "RSSMRA85T10A562A",
            "RSSMRA80A01H501R",
            "codice: RSSMRA85T10A56NH",
            "codice omocodia: rssmra85t10a56nh"
    })
    void possibleFiscalCodeIsBlockedEvenWithWrongChecksumOrOmocodia(String text) {
        assertThatThrownBy(() -> new RequestNote(text)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "mario.rossi@example.org",
            "Contattare la famiglia: Mario.Rossi+casa@posta.example.it.",
            "email (anna_bianchi@sub.dominio.it)",
            "Recapito: info@caffè.example",
            "Recapito: info@xn--caff-8oa.example",
            "Recapito: info@col·legi.example",
            "Recapito: info@xn--collegi-xma.example",
            "Recapito: info＠caffè．example",
            "Recapito info@caffè.example。2 persone in attesa",
            "Recapito info@caffe.it.2 persone in attesa",
            "contatto!@example.org",
            "contatto=@example.org",
            "Recapito \"nome cognome\"@example.org",
            "Recapito nome@[192.0.2.1]",
            "Recapito nome@[IPv6:2001:db8::1]"
    })
    void emailAddressIsBlocked(String text) {
        assertThatThrownBy(() -> new RequestNote(text))
                .isInstanceOf(InvalidNoteException.class)
                .hasMessageContaining("indirizzi email");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Incontro @ sportello alle 10", "Riferimento interno a@b", "chiedere al banco@sede",
            "Ha detto \"va bene\" @ sportello", "Nota \"urgente\": richiamare"})
    void textWithAtSignButNoEmailIsAccepted(String text) {
        assertThat(new RequestNote(text).getValue()).isEqualTo(text);
    }

    @ParameterizedTest @NullAndEmptySource @ValueSource(strings = {"  ", "\t"})
    void blankIsRejected(String text) {
        assertThatThrownBy(() -> new RequestNote(text)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test void lengthWhitespaceAndOperationalText() {
        assertThat(new RequestNote("  Sostegno  ").getValue()).isEqualTo("Sostegno");
        assertThat(new RequestNote("Richiesta supporto alimentare per nucleo in carico (pratica 2026-Q3-0042).").getValue())
                .isEqualTo("Richiesta supporto alimentare per nucleo in carico (pratica 2026-Q3-0042).");
        assertThat(new RequestNote("x".repeat(1000)).getValue()).hasSize(1000);
        assertThat(new RequestNote("x".repeat(1000) + "  ").getValue()).hasSize(1000);
        assertThatThrownBy(() -> new RequestNote("x".repeat(1001))).isInstanceOf(IllegalArgumentException.class);
    }
}