package picus.requests.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.Locale;
import java.util.regex.Pattern;

/** Nota senza dati identificativi: rileva i codici fiscali, non nomi o indirizzi (QS-03). */
@Embeddable
public class RequestNote {
    public static final int MAX_LENGTH = 1000;
    private static final Pattern FISCAL_CODE = Pattern.compile(
        "(?<![A-Z0-9])[A-Z]{6}[0-9LMNPQRSTUV]{2}[ABCDEHLMPRST][0-9LMNPQRSTUV]{2}[A-Z][0-9LMNPQRSTUV]{3}[A-Z](?![A-Z0-9])");
    private static final int[] ODD_LETTERS = {1,0,5,7,9,13,15,17,19,21,2,4,18,20,11,3,6,8,12,14,16,10,22,25,24,23};
    private static final int[] ODD_DIGITS = {1,0,5,7,9,13,15,17,19,21};

    @Column(name = "note", nullable = false, length = MAX_LENGTH)
    private String value;

    protected RequestNote() { }

    public RequestNote(String value) {
        value = value == null ? null : value.trim();
        if (value == null || value.isBlank() || value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("Inserire una nota da 1 a 1000 caratteri, senza dati personali.");
        }
        var matcher = FISCAL_CODE.matcher(value.toUpperCase(Locale.ROOT));
        while (matcher.find()) {
            if (validChecksum(matcher.group())) {
                throw new IllegalArgumentException("La nota non può contenere codici fiscali.");
            }
        }
        this.value = value;
    }

    private static boolean validChecksum(String code) {
        int total = 0;
        for (int i = 0; i < 15; i++) {
            char c = code.charAt(i);
            boolean digit = c >= '0' && c <= '9';
            total += i % 2 == 0 ? (digit ? ODD_DIGITS[c - '0'] : ODD_LETTERS[c - 'A'])
                : (digit ? c - '0' : c - 'A');
        }
        return code.charAt(15) == (char) ('A' + total % 26);
    }

    public String getValue() { return value; }
}
