package picus.shared.domain;

import java.text.Normalizer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Riconoscitore di indirizzi email nel testo libero (#174, QS-03): le note non devono contenere recapiti degli
 * assistiti. Usato dalle note della scheda operatore e delle richieste.
 *
 * <p><b>Perimetro.</b> Riconosce gli indirizzi scritti come si consegnano a un server di posta, cioè la grammatica
 * {@code Mailbox} di RFC 5321 (4.1.2) con le estensioni UTF-8 di RFC 6531:
 * <ul>
 *   <li>parte locale senza virgolette, con tutti i simboli {@code atext} (RFC 5322, 3.2.3), o tra virgolette;</li>
 *   <li>dominio DNS, anche internazionalizzato, o indirizzo IP letterale ({@code [192.0.2.1]},
 *       {@code [IPv6:2001:db8::1]}).</li>
 * </ul>
 * Scelte volute, per non bloccare testo normale:
 * <ul>
 *   <li>il dominio DNS deve avere un'etichetta finale di almeno due lettere o in Punycode, come tutti i domini di
 *       primo livello pubblici: {@code mario@localhost}, {@code ore 10@sede} e {@code a@b.c} restano ammessi;</li>
 *   <li>commenti e spazi che RFC 5322 ammette attorno alle parti ({@code nome(commento)@example.org}) non si
 *       riconoscono: non fanno parte dell'indirizzo che si consegna (RFC 5321);</li>
 *   <li>non si riconoscono gli indirizzi scritti per non essere riconosciuti: per esteso («mario chiocciola esempio
 *       punto it»), con spazi attorno alla {@code @}, in codifica URL ({@code %40}) o come entità HTML.</li>
 * </ul>
 *
 * <p>Domini internazionalizzati: un dominio si può scrivere in Unicode ({@code info@caffè.example}) o in Punycode
 * ({@code info@xn--caff-8oa.example}), e le due forme sono equivalenti. Per riconoscerle entrambe:
 * <ul>
 *   <li>il testo si normalizza in NFKC, così le varianti a larghezza piena ({@code ＠}, {@code ．}) diventano
 *       {@code @} e {@code .};</li>
 *   <li>i punti che IDNA accetta come separatori di etichetta ({@code 。 ｡}) diventano {@code .} (RFC 3490, 3.1);</li>
 *   <li>nelle etichette sono ammessi lettere, segni e cifre Unicode, il trattino e i caratteri contestuali che IDNA
 *       2008 ammette nei domini (RFC 5892, appendice A), tra cui il punto mediano catalano di {@code col·legi}.</li>
 * </ul>
 *
 * <p>Il dominio finisce alla prima etichetta, dopo la prima, di sole lettere (almeno due) o in Punycode
 * {@code xn--}. Quello che segue non conta: un indirizzo resta riconosciuto anche se dopo c'è un punto di fine
 * frase e del testo senza spazio («info@caffè.it。2 persone»).
 *
 * <p>La parte locale può essere anche tra virgolette ({@code "nome cognome"@example.org}, RFC 5322, 3.4.1): il
 * dominio si controlla allo stesso modo. Il testo tra virgolette seguito da uno spazio o da un dominio senza
 * etichetta finale resta ammesso («ha detto "va bene" @ sportello»).
 *
 * <p>Tempo lineare (#240): la regex trova solo «parte locale + @», con quantificatore possessivo e senza ripartire a
 * metà della parte locale; il dominio si legge poi con un ciclo che guarda ogni carattere una volta sola.
 */
public final class EmailAddressDetector {

    /** Caratteri contestuali IDNA 2008 (RFC 5892, appendice A): ZWNJ, ZWJ, punto mediano, keraia, geresh,
     *  gershayim, punto mediano katakana. */
    private static final String IDNA_CONTEXTUAL = "‌‍·͵׳״・";

    /**
     * Parte locale: lettere, segni e cifre Unicode (RFC 6531), i caratteri contestuali IDNA, il punto e i simboli
     * {@code atext} ammessi senza virgolette (RFC 5322, 3.2.3): {@code ! # $ % & ' * + / = ? ^ _ ` { | } ~ -}.
     */
    private static final String LOCAL_CHAR = "[\\p{L}\\p{M}\\p{N}" + IDNA_CONTEXTUAL + ".!#$%&'*+/=?^_`{|}~-]";
    private static final Pattern LOCAL_PART_AND_AT = Pattern.compile("(?<!" + LOCAL_CHAR + ")" + LOCAL_CHAR + "++@");
    private static final Pattern TOP_LEVEL_LABEL =
            Pattern.compile("[\\p{L}\\p{M}]{2,63}|xn--[a-z0-9-]{1,59}", Pattern.CASE_INSENSITIVE);
    private static final int MAX_LABEL_LENGTH = 63;

    /** Il letterale IP più lungo: «IPv6:» e un IPv6 completo con IPv4 finale, 50 caratteri. */
    private static final int MAX_ADDRESS_LITERAL_LENGTH = 50;
    private static final String IPV6_TAG = "IPv6:";
    private static final Pattern DECIMAL_OCTET = Pattern.compile("[0-9]{1,3}");
    private static final Pattern HEX_GROUP = Pattern.compile("[0-9A-Fa-f]{1,4}");

    /** Separatori di etichetta equivalenti al punto che NFKC non converte (RFC 3490, 3.1). */
    private static final Pattern IDEOGRAPHIC_DOTS = Pattern.compile("[\\u3002\\uFF61]");

    private EmailAddressDetector() {
    }

    /**
     * @param text testo libero da ispezionare (può essere {@code null})
     * @return {@code true} se il testo contiene almeno un indirizzo email, in qualsiasi forma equivalente
     */
    public static boolean containsEmailAddress(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String normalized = IDEOGRAPHIC_DOTS.matcher(Normalizer.normalize(text, Normalizer.Form.NFKC)).replaceAll(".");
        Matcher localPart = LOCAL_PART_AND_AT.matcher(normalized);
        while (localPart.find()) {
            if (startsWithDomain(normalized, localPart.end())) {
                return true;
            }
        }
        return containsQuotedLocalPartAddress(normalized);
    }

    /**
     * Cerca gli indirizzi con la parte locale tra virgolette ({@code "nome cognome"@example.org}, RFC 5322, 3.4.1 e
     * 3.2.4). Per ogni {@code "@} la virgoletta di apertura può essere solo la virgoletta non preceduta da
     * {@code \} più vicina a sinistra, perché dentro le virgolette ce ne possono essere solo di precedute da
     * {@code \}. Tra le due virgolette non ci devono essere a capo né altri caratteri di controllo.
     *
     * <p>Tempo lineare: ogni ricerca all'indietro si ferma al più alla virgoletta di chiusura precedente, quindi le
     * ricerche non si sovrappongono.
     */
    private static boolean containsQuotedLocalPartAddress(String text) {
        for (int closing = text.indexOf("\"@"); closing >= 0; closing = text.indexOf("\"@", closing + 1)) {
            if (!isEscaped(text, closing) && hasOpeningQuote(text, closing)
                    && startsWithDomain(text, closing + 2)) {
                return true;
            }
        }
        return false;
    }

    /** {@code true} se prima di {@code closing} c'è una virgoletta di apertura con in mezzo solo testo ammesso. */
    private static boolean hasOpeningQuote(String text, int closing) {
        for (int i = closing - 1; i >= 0; i--) {
            char c = text.charAt(i);
            if (c == '"' && !isEscaped(text, i)) {
                return true;
            }
            if (Character.isISOControl(c) && c != '\t') {
                return false;
            }
        }
        return false;
    }

    /** {@code true} se il carattere in {@code index} è preceduto da un numero dispari di {@code \}. */
    private static boolean isEscaped(String text, int index) {
        int backslashes = 0;
        for (int i = index - 1; i >= 0 && text.charAt(i) == '\\'; i--) {
            backslashes++;
        }
        return backslashes % 2 == 1;
    }

    /**
     * @return {@code true} se in {@code start} comincia un dominio DNS con etichetta finale o un indirizzo letterale
     */
    private static boolean startsWithDomain(String text, int start) {
        if (start < text.length() && text.charAt(start) == '[') {
            return isAddressLiteral(text, start);
        }
        return domainHasTopLevelLabel(text, start);
    }

    /**
     * Indirizzo IP letterale tra parentesi quadre al posto del dominio (RFC 5321, 4.1.2 e 4.1.3): IPv4
     * ({@code [192.0.2.1]}) o IPv6 ({@code [IPv6:2001:db8::1]}, etichetta senza distinzione tra maiuscole e
     * minuscole). Il letterale generico ({@code [etichetta:contenuto]}) non si riconosce: l'unica etichetta registrata
     * presso IANA è {@code IPv6}, quindi un'altra etichetta non porta a nessuna casella e darebbe solo falsi positivi.
     * Si leggono al più {@value #MAX_ADDRESS_LITERAL_LENGTH} caratteri dopo la parentesi.
     */
    private static boolean isAddressLiteral(String text, int openBracket) {
        int limit = Math.min(text.length(), openBracket + 2 + MAX_ADDRESS_LITERAL_LENGTH);
        int closeBracket = -1;
        for (int i = openBracket + 1; i < limit; i++) {
            if (text.charAt(i) == ']') {
                closeBracket = i;
                break;
            }
        }
        if (closeBracket < 0) {
            return false;
        }
        String literal = text.substring(openBracket + 1, closeBracket);
        if (isIpv4(literal)) {
            return true;
        }
        return literal.regionMatches(true, 0, IPV6_TAG, 0, IPV6_TAG.length())
                && isIpv6(literal.substring(IPV6_TAG.length()));
    }

    /** Quattro numeri decimali da 0 a 255 separati da punti (RFC 5321, IPv4-address-literal). */
    private static boolean isIpv4(String value) {
        String[] parts = value.split("\\.", -1);
        if (parts.length != 4) {
            return false;
        }
        for (String part : parts) {
            if (!DECIMAL_OCTET.matcher(part).matches() || Integer.parseInt(part) > 255) {
                return false;
            }
        }
        return true;
    }

    /**
     * Otto gruppi esadecimali, oppure meno gruppi con un solo {@code ::}; gli ultimi due gruppi possono essere un IPv4
     * (RFC 5321, IPv6-addr).
     */
    private static boolean isIpv6(String value) {
        String groups = value;
        int lastColon = value.lastIndexOf(':');
        if (lastColon >= 0 && value.indexOf('.', lastColon) >= 0) {
            if (!isIpv4(value.substring(lastColon + 1))) {
                return false;
            }
            groups = value.substring(0, lastColon + 1) + "0:0";
        }
        int compression = groups.indexOf("::");
        if (compression < 0) {
            return hexGroupCount(groups) == 8;
        }
        if (groups.indexOf("::", compression + 1) >= 0) {
            return false;
        }
        int before = hexGroupCount(groups.substring(0, compression));
        int after = hexGroupCount(groups.substring(compression + 2));
        return before >= 0 && after >= 0 && before + after <= 6;
    }

    /** @return quanti gruppi esadecimali separati da {@code :}, 0 se vuoto, -1 se un gruppo non è valido */
    private static int hexGroupCount(String value) {
        if (value.isEmpty()) {
            return 0;
        }
        String[] groups = value.split(":", -1);
        for (String group : groups) {
            if (!HEX_GROUP.matcher(group).matches()) {
                return -1;
            }
        }
        return groups.length;
    }

    /**
     * Legge, una sola volta, le etichette separate da punti del dominio che inizia in {@code start}.
     *
     * @return {@code true} se dopo la prima etichetta ce n'è una intera di sole lettere o in Punycode
     */
    private static boolean domainHasTopLevelLabel(String text, int start) {
        int labelEnd = labelEnd(text, start);
        if (labelEnd == start) {
            return false;
        }
        while (labelEnd + 1 < text.length() && text.charAt(labelEnd) == '.') {
            int labelStart = labelEnd + 1;
            labelEnd = labelEnd(text, labelStart);
            if (labelEnd == labelStart) {
                return false;
            }
            if (labelEnd - labelStart <= MAX_LABEL_LENGTH
                    && TOP_LEVEL_LABEL.matcher(text.subSequence(labelStart, labelEnd)).matches()) {
                return true;
            }
        }
        return false;
    }

    /** @return la posizione subito dopo l'etichetta che inizia in {@code labelStart} */
    private static int labelEnd(String text, int labelStart) {
        int labelEnd = labelStart;
        while (labelEnd < text.length() && isLabelCodePoint(text.codePointAt(labelEnd))) {
            labelEnd += Character.charCount(text.codePointAt(labelEnd));
        }
        return labelEnd;
    }

    /** Lettera, segno, cifra Unicode, trattino o carattere contestuale IDNA. */
    private static boolean isLabelCodePoint(int codePoint) {
        if (codePoint == '-' || IDNA_CONTEXTUAL.indexOf(codePoint) >= 0 || Character.isLetter(codePoint)) {
            return true;
        }
        int type = Character.getType(codePoint);
        return type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK
                || type == Character.COMBINING_SPACING_MARK || type == Character.DECIMAL_DIGIT_NUMBER
                || type == Character.LETTER_NUMBER || type == Character.OTHER_NUMBER;
    }
}
