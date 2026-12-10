package picus.requests.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Modifica persistita di un appuntamento, visibile nello storico del dettaglio Banco. */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AppointmentChange {
    public enum Action {
        SPOSTATO("Spostato"),
        ANNULLATO("Annullato");
        private final String label;
        Action(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Action action;
    @Column(nullable = false)
    private Instant changedAt;
    @Column(nullable = false)
    private UUID changedBy;
    @Column(length = 200)
    private String changedByName;
    private Instant oldStartsAt;
    private Instant newStartsAt;
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private AppointmentMode oldMode;
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private AppointmentMode newMode;
    @Column(length = AppointmentDetails.PLACE_MAX)
    private String oldPlace;
    @Column(length = AppointmentDetails.PLACE_MAX)
    private String newPlace;
    @Column(length = AppointmentDetails.CONTACT_MAX)
    private String oldContactPerson;
    @Column(length = AppointmentDetails.CONTACT_MAX)
    private String newContactPerson;
    @Column(length = AppointmentDetails.LINK_MAX)
    private String oldVideoLink;
    @Column(length = AppointmentDetails.LINK_MAX)
    private String newVideoLink;
    @Column(length = 500)
    private String reason;

    AppointmentChange(Action action, Instant changedAt, UUID changedBy, String changedByName,
                      Appointment oldAppointment, AppointmentDetails newDetails, String reason) {
        this.action = action;
        this.changedAt = changedAt;
        this.changedBy = changedBy;
        this.changedByName = changedByName;
        this.oldStartsAt = oldAppointment.getStartsAt();
        this.oldMode = oldAppointment.getMode();
        this.oldPlace = oldAppointment.getPlace();
        this.oldContactPerson = oldAppointment.getContactPerson();
        this.oldVideoLink = oldAppointment.getVideoLink();
        if (newDetails != null) {
            this.newStartsAt = newDetails.startsAt();
            this.newMode = newDetails.mode();
            this.newPlace = newDetails.place();
            this.newContactPerson = newDetails.contactPerson();
            this.newVideoLink = newDetails.videoLink();
        }
        this.reason = reason == null || reason.isBlank() ? null : reason.trim();
    }
}
