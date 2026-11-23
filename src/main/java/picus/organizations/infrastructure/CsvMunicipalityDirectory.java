package picus.organizations.infrastructure;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import picus.organizations.api.Municipality;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.api.Province;

/** Comuni, province e adiacenze caricati una volta dai CSV in {@code geo/} sul classpath. */
@Component
class CsvMunicipalityDirectory implements MunicipalityDirectory {

    private final List<Municipality> municipalities;
    private final Map<String, Municipality> byCode;
    private final Map<String, Municipality> byLowerName;
    private final List<Province> provinces;
    private final Map<Province, List<Municipality>> byProvince;
    private final Map<String, Set<String>> adjacency;

    CsvMunicipalityDirectory() {
        Collator collator = Collator.getInstance(Locale.ITALIAN);
        Comparator<Municipality> byName = Comparator.comparing(Municipality::name, collator);

        this.provinces = readRows("geo/province-campania.csv", 4).stream()
            .map(f -> new Province(f[0], f[1], f[2], f[3]))
            .sorted(Comparator.comparing(Province::code))
            .toList();
        Map<String, Province> provinceByCode = new HashMap<>();
        provinces.forEach(p -> provinceByCode.put(p.code(), p));

        this.municipalities = readRows("geo/comuni-campania.csv", 4).stream()
            .map(f -> new Municipality(f[0], f[1], f[2], f[3]))
            .sorted(byName)
            .toList();
        this.byCode = new HashMap<>();
        municipalities.forEach(m -> byCode.put(m.code(), m));
        this.byLowerName = new HashMap<>();
        municipalities.forEach(m -> byLowerName.put(m.name().toLowerCase(Locale.ROOT), m));

        Map<Province, List<Municipality>> grouped = new LinkedHashMap<>();
        provinces.forEach(p -> grouped.put(p, new ArrayList<>()));
        for (Municipality m : municipalities) {
            Province province = provinceByCode.get(m.provinceCode());
            if (province == null) {
                throw new IllegalStateException("Provincia sconosciuta per il comune " + m.code());
            }
            grouped.get(province).add(m);
        }
        Map<Province, List<Municipality>> ordered = new LinkedHashMap<>();
        grouped.forEach((province, list) -> ordered.put(province, List.copyOf(list)));
        this.byProvince = Collections.unmodifiableMap(ordered);

        Map<String, Set<String>> neighbours = new HashMap<>();
        for (String[] f : readRows("geo/comuni-confinanti.csv", 2)) {
            neighbours.computeIfAbsent(f[0], k -> new HashSet<>()).add(f[1]);
            neighbours.computeIfAbsent(f[1], k -> new HashSet<>()).add(f[0]);
        }
        this.adjacency = Map.copyOf(neighbours);
    }

    @Override
    public List<Municipality> all() {
        return municipalities;
    }

    @Override
    public Optional<Municipality> find(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(byCode.get(code.trim()));
    }

    @Override
    public Optional<Municipality> findByName(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(byLowerName.get(name.trim().toLowerCase(Locale.ROOT)));
    }

    @Override
    public List<Province> provinces() {
        return provinces;
    }

    @Override
    public Map<Province, List<Municipality>> byProvince() {
        return byProvince;
    }

    @Override
    public boolean areAdjacent(String codeA, String codeB) {
        if (codeA == null || codeB == null || codeA.equals(codeB)) {
            return false;
        }
        return adjacency.getOrDefault(codeA, Set.of()).contains(codeB);
    }

    /** Legge un CSV UTF-8 saltando l'intestazione; ogni riga deve avere {@code columns} campi non vuoti. */
    private static List<String[]> readRows(String path, int columns) {
        ClassPathResource resource = new ClassPathResource(path);
        if (!resource.exists()) {
            throw new IllegalStateException("File dei comuni mancante: " + path);
        }
        List<String[]> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            reader.readLine(); // intestazione
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String[] fields = line.split(";", -1);
                if (fields.length != columns) {
                    throw new IllegalStateException("Riga malformata in " + path + ": " + line);
                }
                for (int i = 0; i < fields.length; i++) {
                    fields[i] = fields[i].trim();
                    if (fields[i].isEmpty()) {
                        throw new IllegalStateException("Campo vuoto in " + path + ": " + line);
                    }
                }
                rows.add(fields);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Impossibile leggere " + path, e);
        }
        return rows;
    }
}
