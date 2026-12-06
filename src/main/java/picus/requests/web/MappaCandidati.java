package picus.requests.web;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.web.util.UriComponentsBuilder;
import picus.organizations.api.Municipality;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.api.Province;
import picus.providers.api.ProviderView;

/**
 * Stato della mappa dei comuni nel dettaglio Banco, per il template generato {@code fragments/mappa-campania}.
 * I comuni sono colorati per vicinanza al comune della richiesta (US-08a): candidati nello stesso comune, in un
 * comune confinante o più lontano, contati dove lavorano (sede o comune coperto più vicino); i confinanti senza candidati in tinta chiara mostrano la zona. Il comune
 * della richiesta ha la classe {@code richiesta}, quello del candidato scelto il bordo arancio. Inquadratura e
 * linea tra richiesta e candidato scelto le fa {@code mappa-candidati.js}.
 *
 * @param candidatiPerComune numero di candidati per codice ISTAT del comune
 * @param directory comuni e province della Campania
 * @param scelto comune del candidato scelto, o {@code null}
 * @param richiesta comune dell'OPT richiedente, o {@code null} se non è noto
 * @param confinanti codici ISTAT dei comuni confinanti con quello della richiesta
 * @param path pagina del dettaglio: un clic su un comune filtra i candidati per quel comune
 */
public record MappaCandidati(Map<String, Integer> candidatiPerComune, MunicipalityDirectory directory,
        Municipality scelto, Municipality richiesta, Set<String> confinanti, String path) {

    static final String VIEWBOX_REGIONE = "0 0 800 784";

    /** Riquadro di tutta la regione: lo script ci torna quando il candidato scelto non ha un comune sulla mappa. */
    public String getViewBoxRegione() {
        return VIEWBOX_REGIONE;
    }

    static MappaCandidati of(List<ProviderView> candidati, UUID sceltoId, Municipality richiesta,
            MunicipalityDirectory directory, String path) {
        Map<String, Integer> perComune = new HashMap<>();
        // Il candidato sta dove lavora rispetto alla richiesta (sede o comune coperto), come nella tabella.
        candidati.forEach(p -> directory.findByName(p.nearestMunicipality())
            .ifPresent(m -> perComune.merge(m.code(), 1, Integer::sum)));
        Municipality scelto = candidati.stream().filter(p -> p.id().equals(sceltoId)).findFirst()
            .flatMap(p -> directory.findByName(p.nearestMunicipality())).orElse(null);
        // Una passata sui comuni della regione, non una per comune disegnato.
        Set<String> confinanti = richiesta == null ? Set.of() : directory.all().stream()
            .map(Municipality::code)
            .filter(code -> directory.areAdjacent(richiesta.code(), code))
            .collect(Collectors.toUnmodifiableSet());
        return new MappaCandidati(Map.copyOf(perComune), directory, scelto, richiesta, confinanti, path);
    }

    /** Senza JavaScript la mappa resta sulla provincia della richiesta, o del candidato scelto se non è nota. */
    public String viewBox() {
        return Optional.ofNullable(richiesta).or(() -> Optional.ofNullable(scelto))
            .flatMap(m -> directory.provinces().stream()
                .filter(p -> p.code().equals(m.provinceCode())).findFirst())
            .map(Province::viewBox).orElse(VIEWBOX_REGIONE);
    }

    public int candidati(String code) {
        return candidatiPerComune.getOrDefault(code, 0);
    }

    /**
     * Classi del comune: {@code l4} candidati nel comune della richiesta, {@code l3} in un confinante, {@code l2}
     * più lontano, {@code l1} confinante senza candidati, {@code l0} il resto; più {@code richiesta} sul suo comune.
     * Senza comune della richiesta restano due classi: con candidati ({@code l2}) e senza ({@code l0}).
     */
    public String livello(String code) {
        boolean suo = richiesta != null && richiesta.code().equals(code);
        boolean confinante = confinanti.contains(code);
        String livello;
        if (candidati(code) > 0) {
            livello = suo ? "l4" : confinante ? "l3" : "l2";
        } else {
            livello = suo || confinante ? "l1" : "l0";
        }
        return suo ? livello + " richiesta" : livello;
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
        String titolo = nome + ": " + (n == 0 ? "nessun candidato" : n == 1 ? "1 candidato" : n + " candidati");
        if (richiesta != null && richiesta.code().equals(code)) { return titolo + " · comune della richiesta"; }
        return confinanti.contains(code) ? titolo + " · confinante con la richiesta" : titolo;
    }

    /** Il frammento della mappa la chiama per ogni provincia: qui nessuna è attenuata. */
    public String provinciaAttenuata(String provinceCode) {
        return "";
    }
}
