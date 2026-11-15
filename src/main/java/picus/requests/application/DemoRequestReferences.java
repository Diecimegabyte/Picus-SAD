package picus.requests.application;

import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Misure provvisorie dello skeleton (§4.3), da sostituire con catalog.api. Gli erogatori sono di providers. */
@Component
public class DemoRequestReferences {
    public static final UUID MEASURE_ID = UUID.fromString("33333333-3333-3333-3333-333333333333"); // deve coincidere con picus.providers.infrastructure.DemoProvidersInitializer.DEMO_MEASURE_ID
    public List<Option> measures() { return List.of(new Option(MEASURE_ID, "Altro")); }
    public boolean hasMeasure(UUID id) { return MEASURE_ID.equals(id); }
    public String label(UUID id) { return MEASURE_ID.equals(id) ? "Altro" : String.valueOf(id); }
    public record Option(UUID id, String label) { }
}
