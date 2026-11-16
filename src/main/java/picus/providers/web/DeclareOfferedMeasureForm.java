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

/**
 * Form per la dichiarazione delle misure erogate e della capacità (US-05).
 */
public class DeclareOfferedMeasureForm {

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

    public Set<WeeklySlotDto> toSlotSet() {
        Set<WeeklySlotDto> dtos = new HashSet<>();
        if (selectedSlots != null) {
            for (String s : selectedSlots) {
                if (s != null && s.contains("_")) {
                    String[] parts = s.split("_", 2);
                    try {
                        DayOfWeek day = DayOfWeek.valueOf(parts[0]);
                        String timeSlot = parts[1];
                        dtos.add(new WeeklySlotDto(day, timeSlot));
                    } catch (IllegalArgumentException e) {
                        // skip invalid
                    }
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
