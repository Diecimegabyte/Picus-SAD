package picus.providers.web;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import picus.providers.application.WeeklySlotDto;
import picus.providers.domain.TimeSlot;

/**
 * Form per la dichiarazione delle misure erogate e della capacità (US-05).
 */
public class DeclareOfferedMeasureForm {

    private static final String INVALID_SLOT = "Fascia oraria non valida";

    @NotNull(message = "La misura è obbligatoria")
    private UUID measureId;

    @NotEmpty(message = "Selezionare almeno uno slot di disponibilità")
    private List<String> selectedSlots = new ArrayList<>();

    public DeclareOfferedMeasureForm() {}

    public DeclareOfferedMeasureForm(UUID measureId, List<String> selectedSlots) {
        this.measureId = measureId;
        if (selectedSlots != null) {
            this.selectedSlots = selectedSlots;
        }
    }

    public UUID getMeasureId() {
        return measureId;
    }

    public void setMeasureId(UUID measureId) {
        this.measureId = measureId;
    }

    public List<String> getSelectedSlots() {
        return selectedSlots;
    }

    public void setSelectedSlots(List<String> selectedSlots) {
        if (selectedSlots != null) {
            this.selectedSlots = selectedSlots;
        }
    }

    /** Una voce non valida non viene scartata: il form non deve salvare una capacità diversa da quella scelta. */
    public Set<WeeklySlotDto> toSlotSet() {
        Set<WeeklySlotDto> dtos = new HashSet<>();
        if (selectedSlots != null) {
            for (String s : selectedSlots) {
                String[] parts = s == null ? new String[0] : s.split("_", 2);
                if (parts.length != 2) {
                    throw new IllegalArgumentException(INVALID_SLOT);
                }
                try {
                    DayOfWeek day = DayOfWeek.valueOf(parts[0]);
                    TimeSlot timeSlot = TimeSlot.valueOf(parts[1]);
                    dtos.add(new WeeklySlotDto(day, timeSlot.name()));
                } catch (IllegalArgumentException e) {
                    throw new IllegalArgumentException(INVALID_SLOT);
                }
            }
        }
        return dtos;
    }

    public static String formatDay(DayOfWeek day) {
        if (day == null) return "";
        return switch (day) {
            case MONDAY -> "Lunedì";
            case TUESDAY -> "Martedì";
            case WEDNESDAY -> "Mercoledì";
            case THURSDAY -> "Giovedì";
            case FRIDAY -> "Venerdì";
            case SATURDAY -> "Sabato";
            case SUNDAY -> "Domenica";
        };
    }

    /** Valore di una casella del form: formato letto da {@link #toSlotSet()}. */
    public static String slotValue(DayOfWeek day, String timeSlot) {
        return day.name() + "_" + timeSlot;
    }

    /** Traduce MATTINA/POMERIGGIO; ogni altro valore torna invariato. */
    public static String formatTimeSlot(String timeSlot) {
        if ("MATTINA".equalsIgnoreCase(timeSlot)) return "Mattina";
        if ("POMERIGGIO".equalsIgnoreCase(timeSlot)) return "Pomeriggio";
        return timeSlot;
    }
}
