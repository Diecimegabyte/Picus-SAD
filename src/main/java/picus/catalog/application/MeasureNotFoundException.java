package picus.catalog.application;

import java.util.UUID;

public class MeasureNotFoundException extends RuntimeException {

    public MeasureNotFoundException(UUID id) {
        super("Misura non trovata: " + id);
    }
}
