package picus.requests.domain;

import static org.assertj.core.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class RequestNoteTests {
    @ParameterizedTest @ValueSource(strings = {"RSSMRA85T10A562S", "CF RSSMRA85T10A562S", "codice: RSSMRA85T10A562S", "rssmra85t10a562s CF"})
    void fiscalCodeIsBlockedEvenWhenLabelledOrLowerCase(String text) {
        assertThatThrownBy(() -> new RequestNote(text)).isInstanceOf(IllegalArgumentException.class);
    }
    @ParameterizedTest @NullAndEmptySource @ValueSource(strings = {"  ", "\t"})
    void blankIsRejected(String text) {
        assertThatThrownBy(() -> new RequestNote(text)).isInstanceOf(IllegalArgumentException.class);
    }
    @Test void lengthAndWhitespace() {
        assertThat(new RequestNote("  Sostegno  ").getValue()).isEqualTo("Sostegno");
        assertThat(new RequestNote("x".repeat(1000)).getValue()).hasSize(1000);
        assertThat(new RequestNote("x".repeat(1000) + "  ").getValue()).hasSize(1000);
        assertThatThrownBy(() -> new RequestNote("x".repeat(1001))).isInstanceOf(IllegalArgumentException.class);
    }
    @Test void invalidChecksumIsNotAnIdentifiedFiscalCode() {
        assertThat(new RequestNote("RSSMRA85T10A562A").getValue()).isEqualTo("RSSMRA85T10A562A");
    }
    @Test void omocodiaIsRecognized() {
        String base = "RSSMRA85T1LA562";
        int[] odd = {1,0,5,7,9,13,15,17,19,21,2,4,18,20,11,3,6,8,12,14,16,10,22,25,24,23};
        int[] digits = {1,0,5,7,9,13,15,17,19,21};
        int sum = 0;
        for(int i=0;i<15;i++) {
            char c=base.charAt(i);boolean digit=Character.isDigit(c);
            sum += i%2==0 ? (digit?digits[c-'0']:odd[c-'A']) : (digit?c-'0':c-'A');
        }
        String code=base+(char)('A'+sum%26);
        assertThatThrownBy(() -> new RequestNote("codice: "+code)).isInstanceOf(IllegalArgumentException.class);
    }
}
