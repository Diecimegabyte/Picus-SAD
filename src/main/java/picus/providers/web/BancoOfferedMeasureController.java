package picus.providers.web;

import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.organizations.api.Municipality;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.api.Province;
import picus.providers.application.BancoOfferedMeasureView;
import picus.providers.application.OfferedMeasureCsv;
import picus.providers.application.OfferedMeasureService;

/**
 * Consultazione delle dichiarazioni US-05 da parte del Banco, su una mappa dei comuni della Campania.
 * Si sceglie un comune (dalla mappa, dall'elenco o dal filtro) e si vedono le OPT di quel comune con le loro misure.
 * Funziona senza JavaScript: ogni comune della mappa è un link con i parametri del filtro.
 */
@Controller
@RequiredArgsConstructor
public class BancoOfferedMeasureController {
    /** viewBox della mappa intera, come scritto da tools/mappa/genera-mappa.mjs. */
    private static final String VIEWBOX_REGIONE = "0 0 800 784";

    private final OfferedMeasureService offeredMeasures;
    private final MunicipalityDirectory directory;
    private final CatalogQueryService catalog;

    public record OfferedMeasureDisplay(String measureName, List<String> slots) {}
    public record OptDisplay(String name, List<OfferedMeasureDisplay> measures) {}
    public record ComuneCount(Municipality comune, int opt) {}
    public record ProvinciaCount(Province provincia, int comuni, int opt) {}

    // shortcut: filtra in memoria tutte le dichiarazioni; con ~450 OPT sono poche migliaia di righe.
    // Passare a una query per comune se le righe superano ~10k.
    @GetMapping(MappaOfferta.PAGE)
    String list(@RequestParam(required = false) String comune, @RequestParam(required = false) String provincia,
                @RequestParam(required = false) String misura, Model model) {
        List<MeasureView> measures = catalog.activeMeasures();
        Filtri filtri = filtri(measures, comune, provincia, misura);
        Optional<MeasureView> misuraScelta = filtri.misura();
        Optional<Municipality> comuneScelto = filtri.comune();
        Optional<Province> provinciaScelta = filtri.provincia();

        List<BancoOfferedMeasureView> rows = perMisura(filtri);
        Map<String, Integer> optPerComune = countOpt(rows);

        String misuraParam = misuraScelta.map(m -> m.id().toString()).orElse(null);
        model.addAttribute("mappa", new MappaOfferta(optPerComune, directory, comuneScelto.orElse(null),
            provinciaScelta.orElse(null), misuraParam, VIEWBOX_REGIONE));
        model.addAttribute("misure", measures);
        model.addAttribute("misuraScelta", misuraScelta.orElse(null));
        model.addAttribute("province", directory.provinces());
        model.addAttribute("comuniPerProvincia", directory.byProvince());
        model.addAttribute("comuneScelto", comuneScelto.orElse(null));
        model.addAttribute("provinciaScelta", provinciaScelta.orElse(null));

        comuneScelto.ifPresentOrElse(c -> {
            model.addAttribute("opt", optIn(rows, c.code()));
            model.addAttribute("confinanti", directory.all().stream()
                .filter(other -> optPerComune.containsKey(other.code()) && directory.areAdjacent(c.code(), other.code()))
                .map(other -> new ComuneCount(other, optPerComune.get(other.code())))
                .toList());
        }, () -> provinciaScelta.ifPresentOrElse(
            p -> model.addAttribute("comuniConOfferta", directory.byProvince().get(p).stream()
                .filter(m -> optPerComune.containsKey(m.code()))
                .map(m -> new ComuneCount(m, optPerComune.get(m.code())))
                .sorted(Comparator.comparingInt(ComuneCount::opt).reversed())
                .toList()),
            () -> model.addAttribute("riepilogoProvince", riepilogo(rows))));
        return "providers/banco-offered-measures";
    }

    /**
     * CSV dell'offerta con i filtri della pagina (US-33): una riga per OPT e misura. Con un comune scelto le OPT di
     * quel comune, con una provincia quelle dei suoi comuni, altrimenti tutta la Campania; la misura, se scelta,
     * restringe in ogni caso. Sono gli stessi dati che la pagina mostra aprendo i comuni.
     */
    @GetMapping(MappaOfferta.PAGE + "/export.csv")
    ResponseEntity<byte[]> csv(@RequestParam(required = false) String comune, @RequestParam(required = false) String provincia,
                               @RequestParam(required = false) String misura) {
        Filtri filtri = filtri(catalog.activeMeasures(), comune, provincia, misura);
        List<OfferedMeasureCsv.Row> righe = perMisura(filtri).stream()
            .map(r -> Map.entry(r, directory.find(r.municipalityCode())))
            .filter(e -> e.getValue().isPresent())
            .filter(e -> filtri.comune().map(c -> c.code().equals(e.getKey().municipalityCode()))
                .orElseGet(() -> filtri.provincia().map(p -> p.code().equals(e.getValue().get().provinceCode())).orElse(true)))
            .map(e -> new OfferedMeasureCsv.Row(e.getKey().organizationName(), e.getValue().get().name(),
                nomeProvincia(e.getValue().get().provinceCode()), e.getKey().measureName(),
                e.getKey().slots().stream()
                    .map(s -> DeclareOfferedMeasureForm.formatSlot(s.dayOfWeek(), s.startTime(), s.endTime())).toList()))
            .sorted(Comparator.comparing(OfferedMeasureCsv.Row::province)
                .thenComparing(OfferedMeasureCsv.Row::municipality)
                .thenComparing(OfferedMeasureCsv.Row::opt, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(OfferedMeasureCsv.Row::measure))
            .toList();
        String luogo = filtri.comune().map(Municipality::name)
            .or(() -> filtri.provincia().map(Province::name)).orElse("campania");
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                .filename("picus-offerta-" + slug(luogo) + ".csv").build().toString())
            .header("X-Content-Type-Options", "nosniff")
            .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
            .body(OfferedMeasureCsv.of(righe));
    }

    /** Filtri riconosciuti tra quelli arrivati: un valore sconosciuto vale come «tutti», come nella pagina. */
    private record Filtri(Optional<MeasureView> misura, Optional<Municipality> comune, Optional<Province> provincia) {}

    private Filtri filtri(List<MeasureView> measures, String comune, String provincia, String misura) {
        Optional<MeasureView> misuraScelta = measures.stream().filter(m -> m.id().toString().equals(misura)).findFirst();
        Optional<Municipality> comuneScelto = directory.find(comune);
        String provinciaCode = comuneScelto.map(Municipality::provinceCode).orElse(provincia);
        Optional<Province> provinciaScelta = directory.provinces().stream()
            .filter(p -> p.code().equals(provinciaCode)).findFirst();
        return new Filtri(misuraScelta, comuneScelto, provinciaScelta);
    }

    /** Dichiarazioni con un comune noto, ristrette alla misura scelta. */
    private List<BancoOfferedMeasureView> perMisura(Filtri filtri) {
        return offeredMeasures.listForBanco().stream()
            .filter(r -> r.municipalityCode() != null)
            .filter(r -> filtri.misura().isEmpty() || filtri.misura().get().id().equals(r.measureId()))
            .toList();
    }

    private String nomeProvincia(String code) {
        return directory.provinces().stream().filter(p -> p.code().equals(code)).map(Province::name).findFirst().orElse("");
    }

    /** Nome del file in minuscolo, solo lettere e trattini: «Sant'Anastasia» diventa «sant-anastasia». */
    private static String slug(String nome) {
        String base = java.text.Normalizer.normalize(nome, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return base.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }

    private static Map<String, Integer> countOpt(List<BancoOfferedMeasureView> rows) {
        Map<String, Set<UUID>> opt = new HashMap<>();
        rows.forEach(r -> opt.computeIfAbsent(r.municipalityCode(), k -> new HashSet<>()).add(r.organizationId()));
        Map<String, Integer> counts = new HashMap<>();
        opt.forEach((code, ids) -> counts.put(code, ids.size()));
        return counts;
    }

    private static List<OptDisplay> optIn(List<BancoOfferedMeasureView> rows, String code) {
        Map<UUID, OptDisplay> byOpt = new LinkedHashMap<>();
        rows.stream().filter(r -> code.equals(r.municipalityCode()))
            .sorted(Comparator.comparing(BancoOfferedMeasureView::organizationName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(BancoOfferedMeasureView::measureName))
            .forEach(r -> byOpt.computeIfAbsent(r.organizationId(), id -> new OptDisplay(r.organizationName(),
                    new java.util.ArrayList<>()))
                .measures().add(new OfferedMeasureDisplay(r.measureName(), r.slots().stream()
                    .map(s -> DeclareOfferedMeasureForm.formatSlot(s.dayOfWeek(), s.startTime(), s.endTime()))
                    .toList())));
        return List.copyOf(byOpt.values());
    }

    private List<ProvinciaCount> riepilogo(List<BancoOfferedMeasureView> rows) {
        return directory.provinces().stream().map(p -> {
            List<BancoOfferedMeasureView> inProvincia = rows.stream()
                .filter(r -> directory.find(r.municipalityCode()).map(Municipality::provinceCode)
                    .filter(p.code()::equals).isPresent())
                .toList();
            int comuni = (int) inProvincia.stream().map(BancoOfferedMeasureView::municipalityCode).distinct().count();
            int opt = (int) inProvincia.stream().map(BancoOfferedMeasureView::organizationId)
                .filter(Objects::nonNull).distinct().count();
            return new ProvinciaCount(p, comuni, opt);
        }).toList();
    }
}
