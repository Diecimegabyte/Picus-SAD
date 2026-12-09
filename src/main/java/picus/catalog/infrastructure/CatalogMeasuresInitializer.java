package picus.catalog.infrastructure;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import picus.catalog.domain.Measure;
import picus.catalog.domain.MeasureRepository;

/**
 * Precarica all'avvio le 11 misure standardizzate ministeriali più la voce «Altro da definire».
 */
@Component
@Order(1)
@RequiredArgsConstructor
public class CatalogMeasuresInitializer implements ApplicationRunner {

    private static final List<String> INITIAL_MEASURES = List.of(
            "Accoglienza e ascolto",
            "Informazione, consulenza e orientamento",
            "Accompagnamento ai servizi",
            "Sostegno psicologico",
            "Educativa alimentare",
            "Gestione del bilancio familiare",
            "Sostegno scolastico",
            "Sostegno educativo agli adulti",
            "Orientamento alla ricerca di lavoro",
            "Prima assistenza medica",
            "Tutela legale",
            "Altro da definire"
    );

    private final MeasureRepository measureRepository;

    @Override
    public void run(ApplicationArguments args) {
        if (measureRepository.count() > 0) {
            return;
        }
        for (String measureName : INITIAL_MEASURES) {
            String typology = measureName.equals("Altro da definire") ? "Altro" : Measure.STANDARD_TYPOLOGY;
            measureRepository.save(new Measure(measureName, "Misura di sostegno: " + measureName, typology, true,
                    Measure.SYSTEM_ACTOR));
        }
    }
}