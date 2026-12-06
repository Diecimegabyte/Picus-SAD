package picus.requests.web;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.web.util.UriComponentsBuilder;
import picus.organizations.api.Municipality;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.api.Province;
import picus.providers.api.ProviderView;
import picus.requests.application.CandidateLoad;

/**
 * Stato della mappa dei comuni nel dettaglio Banco, per il template generato {@code fragments/mappa-campania}:
 * i comuni con erogatori candidati sono colorati, quello del candidato scelto è evidenziato e la mappa parte
 * dalla sua provincia. Lo zoom sul comune quando si cambia scelta lo fa {@code mappa-candidati.js}.
 *
 * @param candidatiPerComune numero di candidati per codice ISTAT del comune
 * @param inCaricoPerComune pratiche in carico ai candidati del comune (US-31), per codice ISTAT
 * @param directory comuni e province della Campania
 * @param scelto comune del candidato scelto, o {@code null}
 * @param path pagina del dettaglio: un clic su un comune filtra i candidati per quel comune
 */
public record MappaCandidati(Map<String, Integer> candidatiPerComune, Map<String, Long> inCaricoPerComune,
        MunicipalityDirectory directory, Municipality scelto, String path) {

    static final String VIEWBOX_REGIONE = "0 0 800 784";

    /** Riquadro di tutta la regione: lo script ci torna quando il candidato scelto non ha un comune sulla mappa. */
    public String getViewBoxRegione() {
        return VIEWBOX_REGIONE;
    }

    static MappaCandidati of(List<ProviderView> candidati, Map<UUID, CandidateLoad> carichi, UUID sceltoId,
            MunicipalityDirectory directory, String path) {
        Map<String, Integer> perComune = new HashMap<>();
        Map<String, Long> inCarico = new HashMap<>();
        candidati.forEach(p -> directory.findByName(p.municipality()).ifPresent(m -> {
            perComune.merge(m.code(), 1, Integer::sum);
            inCarico.merge(m.code(), carichi.getOrDefault(p.id(), CandidateLoad.NONE).total(), Long::sum);
        }));
        Municipality scelto = candidati.stream().filter(p -> p.id().equals(sceltoId)).findFirst()
            .flatMap(p -> directory.findByName(p.municipality())).orElse(null);
        return new MappaCandidati(Map.copyOf(perComune), Map.copyOf(inCarico), directory, scelto, path);
    }

    /** Senza JavaScript la mappa resta sulla provincia del candidato scelto. */
    public String viewBox() {
        return Optional.ofNullable(scelto).flatMap(m -> directory.provinces().stream()
                .filter(p -> p.code().equals(m.provinceCode())).findFirst())
            .map(Province::viewBox).orElse(VIEWBOX_REGIONE);
    }

    public int candidati(String code) {
        return candidatiPerComune.getOrDefault(code, 0);
    }

    public String livello(String code) {
        return candidati(code) > 0 ? "l2" : "l0";
    }

    public String href(String code) {
        return UriComponentsBuilder.fromPath(path)
            .queryParam("q", directory.find(code).map(Municipality::name).orElse(code)).encode().toUriString();
    }

    /** Valore di {@code aria-current}: {@code null} toglie l'attributo dai comuni non scelti. */
    public String corrente(String code) {
        return scelto != null && scelto.code().equals(code) ? "true" : null;
    }

    public String titolo(String code) {
        String nome = directory.find(code).map(Municipality::name).orElse(code);
        int n = candidati(code);
        if (n == 0) { return nome + ": nessun candidato"; }
        long carico = inCaricoPerComune.getOrDefault(code, 0L);
        return nome + ": " + (n == 1 ? "1 candidato" : n + " candidati")
            + ", " + (carico == 1 ? "1 pratica" : carico + " pratiche") + " in carico";
    }

    /** Il frammento della mappa la chiama per ogni provincia: qui nessuna è attenuata. */
    public String provinciaAttenuata(String provinceCode) {
        return "";
    }
}
