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
 * Codici catastali dei comuni italiani attuali, caricati una volta da {@code geo/codici-catastali.csv}.
 *
 * <p>Il file viene dall'elenco ufficiale dei comuni ISTAT (colonne codice catastale, denominazione italiana e sigla
 * automobilistica). Non contiene i comuni soppressi né gli Stati esteri (codici {@code Z…}).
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
            reader.readLine(); // intestazione
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split(";", -1);
                if (fields.length == 3 && !fields[0].isBlank()) {
                    loaded.put(fields[0].trim(), fields[1].trim() + " (" + fields[2].trim() + ")");
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("File dei codici catastali non leggibile: " + PATH, e);
        }
        this.places = Map.copyOf(loaded);
    }

    @Override
    public Optional<String> placeOf(String cadastralCode) {
        return cadastralCode == null
                ? Optional.empty()
                : Optional.ofNullable(places.get(cadastralCode.trim().toUpperCase(Locale.ROOT)));
    }
}
