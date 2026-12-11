package picus.requests.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import picus.requests.domain.RecipientType;
import picus.requests.domain.RequestStatus;

/**
 * Vista per l'OPT: espone solo l’erogatore che ha accettato, mai i tentativi intermedi, l'appuntamento corrente
 * (US-37), {@code null} finché non c'è o dopo un «Non svolto», e lo storico degli eventuali appuntamenti precedenti
 * segnati «Non svolto» (US-41).
 */
public record RequestDetails(
        UUID id,
        UUID measureId,
        String measureName,
        RecipientType recipientType,
        String note,
        RequestStatus status,
        Instant createdAt,
        String rejectionReason,
        AcceptedProviderView acceptedProvider,
        Long number,
        AppointmentView appointment,
        List<AppointmentView> pastNotHeldAppointments) {
    public RequestDetails {
        pastNotHeldAppointments = pastNotHeldAppointments == null ? List.of() : List.copyOf(pastNotHeldAppointments);
    }

    public String reference() { return RequestReference.format(number); }
}
