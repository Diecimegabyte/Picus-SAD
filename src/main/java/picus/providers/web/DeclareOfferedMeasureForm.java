package picus.providers.web;

import jakarta.validation.constraints.NotNull;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import picus.providers.application.WeeklySlotDto;

/**
 * Form per la dichiarazione delle misure erogate e della capacità (US-05).
 *
 * <p>La capacità è una lista di righe (giorno, dalle, alle): le righe vuote sono ignorate.
 */
public class DeclareOfferedMeasureForm {

    /** Righe vuote in coda, per aggiungere fasce senza ricaricare il form. */
    static final int BLANK_ROWS = 3;

    private static final DateTimeFormatter HOUR_MINUTE = DateTimeFormatter.ofPattern("HH:mm");

    @NotNull(message = "La misura è obbligatoria")
    private UUID measureId;

    private List<SlotRow> slotRows = new ArrayList<>();

    public DeclareOfferedMeasureForm() {
        this(null, List.of());
    }

    public DeclareOfferedMeasureForm(UUID measureId, List<SlotRow> rows) {
        this.measureId = measureId;
        this.slotRows = new ArrayList<>(rows);
        for (int i = 0; i < BLANK_ROWS; i++) {
            this.slotRows.add(new SlotRow());
        }
    }

    public UUID getMeasureId() {
        return measureId;
    }

    public void setMeasureId(UUID measureId) {
        this.measureId = measureId;
    }

    public List<SlotRow> getSlotRows() {
        return slotRows;
    }

    public void setSlotRows(List<SlotRow> slotRows) {
        if (slotRows != null) {
            this.slotRows = slotRows;
        }
    }

    /**
     * Converte le righe compilate. Le righe vuote sono saltate; una riga parziale passa al dominio,
     * che rifiuta giorno o orari mancanti. Testo non valido dà errore in italiano.
     */
    public List<WeeklySlotDto> toSlots() {
        List<WeeklySlotDto> dtos = new ArrayList<>();
        for (SlotRow row : slotRows) {
            if (row.isBlank()) {
                continue;
            }
            dtos.add(new WeeklySlotDto(parseDay(row.getDay()), parseTime(row.getStart()), parseTime(row.getEnd())));
        }
        return dtos;
    }

    private static DayOfWeek parseDay(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return DayOfWeek.valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Giorno non valido");
        }
    }

    private static LocalTime parseTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalTime.parse(value.trim(), HOUR_MINUTE);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Orario non valido: usare il formato HH:mm");
        }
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

    /** Formato di visualizzazione di una fascia, es. «Lunedì 08:00–17:00». */
    public static String formatSlot(DayOfWeek day, LocalTime start, LocalTime end) {
        return formatDay(day) + " " + HOUR_MINUTE.format(start) + "–" + HOUR_MINUTE.format(end);
    }

    /** Una riga del form: valori testuali come arrivano dal browser. */
    public static class SlotRow {
        private String day;
        private String start;
        private String end;

        public SlotRow() {}

        public SlotRow(DayOfWeek day, LocalTime start, LocalTime end) {
            this.day = day.name();
            this.start = HOUR_MINUTE.format(start);
            this.end = HOUR_MINUTE.format(end);
        }

        public String getDay() {
            return day;
        }

        public void setDay(String day) {
            this.day = day;
        }

        public String getStart() {
            return start;
        }

        public void setStart(String start) {
            this.start = start;
        }

        public String getEnd() {
            return end;
        }

        public void setEnd(String end) {
            this.end = end;
        }

        boolean isBlank() {
            return (day == null || day.isBlank()) && (start == null || start.isBlank()) && (end == null || end.isBlank());
        }
    }
}
