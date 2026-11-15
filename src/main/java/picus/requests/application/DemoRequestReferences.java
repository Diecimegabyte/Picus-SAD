package picus.requests.application;

import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Elenchi provvisori ammessi dallo skeleton (§4.3), da sostituire con catalog.api e providers.api. */
@Component
public class DemoRequestReferences {
    public static final UUID MEASURE_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    public static final UUID PROVIDER_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    public List<Option> measures() { return List.of(new Option(MEASURE_ID, "Altro")); }
    public List<Option> providers() { return List.of(new Option(PROVIDER_ID, "Centro PICUS")); }
    public boolean hasMeasure(UUID id) { return MEASURE_ID.equals(id); }
    public boolean hasProvider(UUID id) { return PROVIDER_ID.equals(id); }
    public record Option(UUID id, String label) { }
}
