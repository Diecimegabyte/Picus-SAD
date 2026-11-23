package picus.providers.web;

import java.util.Map;
import org.springframework.web.util.UriComponentsBuilder;
import picus.organizations.api.Municipality;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.api.Province;

/**
 * Stato della mappa dei comuni per il template generato {@code fragments/mappa-campania}: per ogni comune
 * il livello di colore, il link, il titolo e se è quello scelto. Il template chiama questi metodi per codice ISTAT.
 *
 * @param optPerComune numero di OPT con offerta per codice ISTAT del comune
 * @param directory comuni e province della Campania
 * @param comune comune scelto, o {@code null}
 * @param provincia provincia su cui la mappa è zoomata, o {@code null} per tutta la regione
 * @param misura misura scelta nel filtro, o {@code null}: i link dei comuni la conservano
 * @param viewBoxRegione viewBox della mappa intera
 */
public record MappaOfferta(Map<String, Integer> optPerComune, MunicipalityDirectory directory, Municipality comune,
        Province provincia, String misura, String viewBoxRegione) {

    static final String PAGE = "/banco/offered-measures";

    /** Soglie delle classi di colore: 0, 1, 2-4, 5-9, 10 o più OPT. Le ripete la legenda del template. */
    static String classe(int opt) {
        if (opt <= 0) { return "l0"; }
        if (opt == 1) { return "l1"; }
        if (opt <= 4) { return "l2"; }
        if (opt <= 9) { return "l3"; }
        return "l4";
    }

    public String viewBox() {
        return provincia == null ? viewBoxRegione : provincia.viewBox();
    }

    public int opt(String code) {
        return optPerComune.getOrDefault(code, 0);
    }

    public String livello(String code) {
        return classe(opt(code));
    }

    public String href(String code) {
        return UriComponentsBuilder.fromPath(PAGE).queryParam("comune", code)
            .queryParamIfPresent("misura", java.util.Optional.ofNullable(misura)).toUriString();
    }

    /** Valore di {@code aria-current}: {@code null} toglie l'attributo dai comuni non scelti. */
    public String corrente(String code) {
        return comune != null && comune.code().equals(code) ? "true" : null;
    }

    public String titolo(String code) {
        String nome = directory.find(code).map(Municipality::name).orElse(code);
        int n = opt(code);
        return nome + ": " + (n == 0 ? "nessuna OPT" : n == 1 ? "1 OPT" : n + " OPT");
    }

    /** Con lo zoom su una provincia, le altre restano visibili ma attenuate. */
    public String provinciaAttenuata(String provinceCode) {
        return provincia != null && !provincia.code().equals(provinceCode) ? "attenuata" : "";
    }
}
