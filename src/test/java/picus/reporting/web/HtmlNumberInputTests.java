package picus.reporting.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class HtmlNumberInputTests {

    @Test
    void acceptsEveryValidFloatingPointNumberOfHtml() {
        assertThat(HtmlNumberInput.parse("5")).contains(new BigDecimal("5"));
        assertThat(HtmlNumberInput.parse("5.0")).contains(new BigDecimal("5.0"));
        assertThat(HtmlNumberInput.parse(".5")).contains(new BigDecimal("0.5"));
        assertThat(HtmlNumberInput.parse("-0")).contains(BigDecimal.ZERO);
        assertThat(HtmlNumberInput.parse("1e3")).hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo("1000"));
        assertThat(HtmlNumberInput.parse("2.5E-1")).hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo("0.25"));
    }

    @Test
    void rejectsWhatTheBrowserWouldNotSend() {
        // Il browser svuota il campo con questi valori; il server li rifiuta allo stesso modo.
        for (String invalid : List.of("", " 5", "5 ", "+5", "5.", "1e", "e3", "0x10", "1,5", "abc", "Infinity", "NaN",
                "1e99999999999")) {
            assertThat(HtmlNumberInput.parse(invalid)).as(invalid).isEmpty();
        }
        assertThat(HtmlNumberInput.parse(null)).isEmpty();
        assertThat(HtmlNumberInput.parse("1".repeat(64))).isPresent();
        assertThat(HtmlNumberInput.parse("1".repeat(65))).isEmpty();
    }

    @Test
    void wholeNumbersCanBeWrittenWithDecimalsOrExponent() {
        assertThat(HtmlNumberInput.parseWhole("5")).contains(5);
        assertThat(HtmlNumberInput.parseWhole("5.0")).contains(5);
        assertThat(HtmlNumberInput.parseWhole("1e3")).contains(1000);
        assertThat(HtmlNumberInput.parseWhole("2.50e1")).contains(25);
        assertThat(HtmlNumberInput.parseWhole("-0")).contains(0);
        assertThat(HtmlNumberInput.parseWhole("-3")).contains(-3);
    }

    @Test
    void fractionsAreNotWholeNumbers() {
        assertThat(HtmlNumberInput.parseWhole("5.5")).isEmpty();
        assertThat(HtmlNumberInput.parseWhole("1e-1")).isEmpty();
        assertThat(HtmlNumberInput.parseWhole("1e-999999999")).isEmpty();
    }

    @Test
    void hugeValuesBecomeTheIntLimitWithoutBeingComputed() {
        assertThat(HtmlNumberInput.parseWhole("1e999999999")).contains(Integer.MAX_VALUE);
        assertThat(HtmlNumberInput.parseWhole("-1e999999999")).contains(Integer.MIN_VALUE);
        assertThat(HtmlNumberInput.parseWhole("99999999999")).contains(Integer.MAX_VALUE);
    }
}
