package picus.reporting.infrastructure;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import picus.reporting.domain.BirthPlaceDirectory;

/**
 * Codici catastali dei comuni italiani, caricati una volta da {@code geo/codici-catastali.csv}.
 *
 * <p>Il file unisce i comuni attivi e quelli soppressi degli elenchi Istat SITUAS (fonte, data e trasformazioni in
 * {@code geo/codici-catastali.FONTE.md}). Colonne: codice catastale, denominazione, sigla, anno di soppressione
 * (vuoto per i comuni attivi). Gli Stati esteri (codici {@code Z…}) non ci sono.
 */
@Component
class CsvBirthPlaceDirectory implements BirthPlaceDirectory {

    static final String PATH = "geo/codici-catastali.csv";

    private final Map<String, String> places;

    CsvBirthPlaceDirectory() {
        ClassPathResource resource = new ClassPathResource(PATH);
        Map<String, String> loaded = new HashMap<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            if (header == null || header.split(";", -1).length != 4) {
                throw new IllegalStateException("Intestazione dei codici catastali mancante o non valida: " + PATH);
            }
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split(";", -1);
                if (fields.length == 4 && !fields[0].isBlank()) {
                    loaded.put(fields[0].trim(), describe(fields[1].trim(), fields[2].trim(), fields[3].trim()));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("File dei codici catastali non leggibile: " + PATH, e);
        }
        this.places = Map.copyOf(loaded);
    }

    private static String describe(String name, String province, String suppressedIn) {
        String place = province.isEmpty() ? name : name + " (" + province + ")";
        return suppressedIn.isEmpty() ? place : place + ", comune soppresso nel " + suppressedIn;
    }

    @Override
    public Optional<String> placeOf(String cadastralCode) {
        return cadastralCode == null
                ? Optional.empty()
                : Optional.ofNullable(places.get(cadastralCode.trim().toUpperCase(Locale.ROOT)));
    }
}
