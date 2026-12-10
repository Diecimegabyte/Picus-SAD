package picus.requests.application;

import java.time.Instant;
import picus.requests.domain.AppointmentChange;

public record AppointmentHistoryView(AppointmentChange.Action action, Instant changedAt, String changedByName,
                                     Instant oldStartsAt, Instant newStartsAt, String reason) {
}
