package picus.requests.domain;

import lombok.Getter;

/** Motivo per cui un appuntamento non si è svolto (US-41). */
@Getter
public enum AppointmentNotHeldReason {
    PERSONA_NON_PRESENTATA("Persona non presentata"),
    EROGATORE_NON_DISPONIBILE("Erogatore non disponibile"),
    ALTRO("Altro");

    private final String label;

    AppointmentNotHeldReason(String label) {
        this.label = label;
    }
}
