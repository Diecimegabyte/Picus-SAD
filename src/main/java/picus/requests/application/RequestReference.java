package picus.requests.application;

import java.util.Locale;

/** Numero pubblico stabile: cinque cifre minime, senza troncamento oltre 99999. */
public final class RequestReference {
    private RequestReference() { }

    public static String format(Long number) {
        return number == null ? "Richiesta" : String.format(Locale.ROOT, "Richiesta %05d", number);
    }
}
