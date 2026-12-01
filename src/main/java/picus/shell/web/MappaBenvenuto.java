package picus.shell.web;

/**
 * Mappa decorativa della pagina di benvenuto: lo stesso frammento {@code fragments/mappa-campania} dell'Offerta delle
 * OPT, ma senza dati. Non legge nessun modulo: ogni comune ha una tonalità fissa ricavata dal suo codice ISTAT, così la
 * mappa non è un'unica massa verde e non serve JavaScript. È nascosta agli screen reader perché non dà informazioni.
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
     * Tonalità decorativa fissa del comune (classi {@code t1}-{@code t4} di {@code static/css/benvenuto.css}).
     *
     * @param code codice ISTAT del comune
     * @return una delle quattro classi, sempre la stessa per lo stesso comune
     */
    public String livello(String code) {
        int bucket = Math.floorMod(Integer.rotateLeft(code.hashCode() * 0x9E3779B1, 7), 100);
        return bucket < 32 ? "t1" : bucket < 62 ? "t2" : bucket < 85 ? "t3" : "t4";
    }

    /**
     * Nessun collegamento: la mappa è decorativa.
     *
     * @param code codice ISTAT del comune
     * @return sempre {@code null}, che toglie l'attributo
     */
    public String href(String code) {
        return null;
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
