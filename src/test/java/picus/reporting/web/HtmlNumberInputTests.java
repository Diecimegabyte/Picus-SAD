package picus.reporting.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class HtmlNumberInputTests {

    @Test
    void acceptsEveryValidFloatingPointNumberOfHtml() {
        assertThat(HtmlNumberInput.parse("5")).hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo("5"));
        assertThat(HtmlNumberInput.parse("5.0")).hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo("5"));
        assertThat(HtmlNumberInput.parse(".5")).hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo("0.5"));
        assertThat(HtmlNumberInput.parse("-0")).contains(BigDecimal.ZERO);
        assertThat(HtmlNumberInput.parse("-2.5")).hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo("-2.5"));
        assertThat(HtmlNumberInput.parse("1e3")).hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo("1000"));
        assertThat(HtmlNumberInput.parse("2.5E-1")).hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo("0.25"));
        assertThat(HtmlNumberInput.parse("1e+2")).hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo("100"));
    }

    @Test
    void rejectsWhatTheBrowserWouldNotSend() {
        // Il browser svuota il campo con questi valori; il server li rifiuta allo stesso modo.
        for (String invalid : List.of("", "-", ".", " 5", "5 ", "+5", "5.", "1e", "e3", "0x10", "1,5", "abc",
                "Infinity", "NaN", "1e3.5")) {
            assertThat(HtmlNumberInput.parse(invalid)).as(invalid).isEmpty();
        }
        assertThat(HtmlNumberInput.parse(null)).isEmpty();
    }

    @Test
    void longRepresentationsOfSmallValuesKeepTheirValue() {
        // Zeri iniziali e finali non hanno limiti di lunghezza nell'HTML: il valore resta quello scritto.
        String zeros = "0".repeat(100_000);
        assertThat(HtmlNumberInput.parseWhole(zeros + "5")).contains(5);
        assertThat(HtmlNumberInput.parseWhole("5." + zeros)).contains(5);
        assertThat(HtmlNumberInput.parseWhole("5" + zeros + "e-100000")).contains(5);
        assertThat(HtmlNumberInput.parseWhole("0." + zeros + "5e100001")).contains(5);
        assertThat(HtmlNumberInput.parseWhole("5e-" + zeros + "0")).contains(5);
        assertThat(HtmlNumberInput.parse(zeros + "25.50" + zeros))
                .hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo("25.5"));
        assertThat(HtmlNumberInput.parse("-" + zeros)).contains(BigDecimal.ZERO);
    }

    @Test
    void manySignificantDigitsKeepRangeIntegralityAndDecimals() {
        // Oltre 64 cifre significative quelle in eccesso diventano un 1: le proprietà del valore restano.
        String ones = "1".repeat(100);
        assertThat(HtmlNumberInput.parseWhole(ones)).contains(Integer.MAX_VALUE);
        assertThat(HtmlNumberInput.parseWhole("-" + ones)).contains(Integer.MIN_VALUE);
        assertThat(HtmlNumberInput.parseWhole("1." + ones)).isEmpty();
        // 1 seguito da 98 zeri e da un 1, diviso per 10^99: non è intero né ha al massimo due decimali.
        String almostOne = "1" + "0".repeat(98) + "1e-99";
        assertThat(HtmlNumberInput.parseWhole(almostOne)).isEmpty();
        assertThat(HtmlNumberInput.parse(almostOne))
                .hasValueSatisfying(v -> assertThat(v.stripTrailingZeros().scale()).isGreaterThan(2));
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
        assertThat(HtmlNumberInput.parseWhole("1e-99999999999999999999")).isEmpty();
    }

    @Test
    void hugeValuesBecomeTheIntLimitWithoutBeingComputed() {
        assertThat(HtmlNumberInput.parseWhole("1e999999999")).contains(Integer.MAX_VALUE);
        assertThat(HtmlNumberInput.parseWhole("-1e999999999")).contains(Integer.MIN_VALUE);
        assertThat(HtmlNumberInput.parseWhole("1e99999999999999999999")).contains(Integer.MAX_VALUE);
        assertThat(HtmlNumberInput.parseWhole("99999999999")).contains(Integer.MAX_VALUE);
        assertThat(HtmlNumberInput.parseWhole("2147483647")).contains(Integer.MAX_VALUE);
        assertThat(HtmlNumberInput.parseWhole("-2147483648")).contains(Integer.MIN_VALUE);
    }
}
