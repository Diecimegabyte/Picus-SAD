package picus.providers.application;

import java.util.List;
import java.util.UUID;
import picus.providers.api.WeeklySlotView;

/** Dati di sola lettura del caso d'uso Banco; nessuna entità JPA esposta al controller. */
public record BancoOfferedMeasureView(UUID organizationId, String organizationName,
                                     String measureName, List<WeeklySlotView> slots) {
    public BancoOfferedMeasureView {
        slots = List.copyOf(slots);
    }
}
