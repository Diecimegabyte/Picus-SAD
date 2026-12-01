package picus.shell.web;

/**
 * Mappa decorativa della pagina di benvenuto: lo stesso frammento {@code fragments/mappa-campania} dell'Offerta delle
 * OPT, ma senza dati. Non legge nessun modulo: i colori e i segnali sono messi da {@code static/js/benvenuto.js}.
 *
 * <p>Il link di ogni comune porta solo il suo codice ISTAT ({@code #c063049}), che lo script usa per riconoscerlo;
 * la mappa è nascosta agli screen reader perché non dà informazioni.
 */
public record MappaBenvenuto() {

    /** Riquadro dell'intera regione, come in {@code fragments/mappa-campania.html}. */
    private static final String VIEW_BOX = "0 0 800 784";

    /**
     * Riquadro visibile.
     *
     * @return l'intera Campania
     */
    public String viewBox() {
        return VIEW_BOX;
    }

    /**
     * Classe di colore: nessuna, la assegna lo script.
     *
     * @param code codice ISTAT del comune
     * @return stringa vuota
     */
    public String livello(String code) {
        return "";
    }

    /**
     * Ancora con il codice del comune, letta dallo script.
     *
     * @param code codice ISTAT del comune
     * @return {@code #c} seguito dal codice
     */
    public String href(String code) {
        return "#c" + code;
    }

    /**
     * Nessun comune è scelto.
     *
     * @param code codice ISTAT del comune
     * @return sempre {@code null}, che toglie l'attributo
     */
    public String corrente(String code) {
        return null;
    }

    /**
     * Titolo vuoto: la mappa è decorativa.
     *
     * @param code codice ISTAT del comune
     * @return stringa vuota
     */
    public String titolo(String code) {
        return "";
    }

    /**
     * Nessuna provincia attenuata.
     *
     * @param provinceCode codice della provincia
     * @return stringa vuota
     */
    public String provinciaAttenuata(String provinceCode) {
        return "";
    }
}
