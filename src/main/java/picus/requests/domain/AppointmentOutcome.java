package picus.requests.domain;

import lombok.Getter;

/** Esito di un appuntamento registrato dopo il suo orario (US-41). */
@Getter
public enum AppointmentOutcome {
    SVOLTO("Svolto"),
    NON_SVOLTO("Non svolto");

    private final String label;

    AppointmentOutcome(String label) {
        this.label = label;
    }
}
