package picus.requests.domain;

import static org.assertj.core.api.Assertions.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Regole dell'esito dell'appuntamento (US-41): orario passato, motivi, testo per «Altro», nuovo appuntamento. */
class AppointmentOutcomeTests {
    static final Instant NOW = Instant.parse("2026-12-11T10:00:00Z");
    static final Instant FUTURE = NOW.plus(2, ChronoUnit.HOURS);
    static final Instant AFTER = FUTURE.plus(1, ChronoUnit.HOURS);
    static final UUID PROVIDER = UUID.randomUUID();
    static final UUID USER = UUID.randomUUID();

    static ServiceRequest scheduledRequest() {
        var request = new ServiceRequest(UUID.randomUUID(), UUID.randomUUID(), RecipientType.SINGOLO, "Bisogno di sostegno");
        request.takeCharge();
        request.recordAcceptance(request.proposeToProvider(PROVIDER));
        request.scheduleAppointment(AppointmentTests.inPerson(FUTURE), USER, NOW);
        return request;
    }

    static InvalidAppointmentException invalid(Runnable action) {
        return catchThrowableOfType(InvalidAppointmentException.class, action::run);
    }

    @Test void outcomeDetailsValidateChoiceAndPrivacyForAltro() {
        var held = new AppointmentOutcomeDetails(AppointmentOutcome.SVOLTO,
            AppointmentNotHeldReason.ALTRO, "ignorato");
        assertThat(held.notHeldReason()).isNull();
        assertThat(held.otherReasonDetail()).isNull();

        var standard = new AppointmentOutcomeDetails(AppointmentOutcome.NON_SVOLTO,
            AppointmentNotHeldReason.PERSONA_NON_PRESENTATA, "ignorato");
        assertThat(standard.notHeldReason()).isEqualTo(AppointmentNotHeldReason.PERSONA_NON_PRESENTATA);
        assertThat(standard.otherReasonDetail()).isNull();

        var other = new AppointmentOutcomeDetails(AppointmentOutcome.NON_SVOLTO,
            AppointmentNotHeldReason.ALTRO, "  Sede temporaneamente chiusa per guasto  ");
        assertThat(other.otherReasonDetail()).isEqualTo("Sede temporaneamente chiusa per guasto");

        assertThat(invalid(() -> new AppointmentOutcomeDetails(null, null, null)).getField()).isEqualTo("outcome");
        assertThat(invalid(() -> new AppointmentOutcomeDetails(AppointmentOutcome.NON_SVOLTO, null, null)).getField())
            .isEqualTo("notHeldReason");
        assertThat(invalid(() -> new AppointmentOutcomeDetails(AppointmentOutcome.NON_SVOLTO,
            AppointmentNotHeldReason.ALTRO, "   ")).getField()).isEqualTo("otherReasonDetail");
        assertThat(invalid(() -> new AppointmentOutcomeDetails(AppointmentOutcome.NON_SVOLTO,
            AppointmentNotHeldReason.ALTRO, "x".repeat(AppointmentOutcomeDetails.OTHER_REASON_MAX + 1))).getField())
            .isEqualTo("otherReasonDetail");
        assertThat(invalid(() -> new AppointmentOutcomeDetails(AppointmentOutcome.NON_SVOLTO,
            AppointmentNotHeldReason.ALTRO, "Assente RSSMRA85T10A562S")).getMessage()).contains("codici fiscali");
        assertThat(invalid(() -> new AppointmentOutcomeDetails(AppointmentOutcome.NON_SVOLTO,
            AppointmentNotHeldReason.ALTRO, "Contattare mario@example.org")).getMessage()).contains("indirizzi email");
    }

    @Test void cannotRecordOutcomeBeforeOrAtAppointmentTime() {
        var request = scheduledRequest();
        var held = new AppointmentOutcomeDetails(AppointmentOutcome.SVOLTO, null, null);

        assertThatThrownBy(() -> request.recordAppointmentOutcome(held, USER, NOW))
            .isInstanceOf(InvalidTransitionException.class);
        assertThatThrownBy(() -> request.recordAppointmentOutcome(held, USER, FUTURE))
            .isInstanceOf(InvalidTransitionException.class);
        assertThat(request.getAppointment()).hasValueSatisfying(a -> assertThat(a.hasOutcome()).isFalse());
    }

    @Test void heldAppointmentLocksFurtherOutcomesAndRescheduling() {
        var request = scheduledRequest();
        var held = new AppointmentOutcomeDetails(AppointmentOutcome.SVOLTO, null, null);

        request.recordAppointmentOutcome(held, USER, AFTER);

        assertThat(request.getStatus()).isEqualTo(RequestStatus.ACCETTATA);
        assertThat(request.getAppointment()).hasValueSatisfying(a -> {
            assertThat(a.isHeld()).isTrue();
            assertThat(a.getOutcomeRecordedAt()).isEqualTo(AFTER);
            assertThat(a.getOutcomeRecordedBy()).isEqualTo(USER);
        });
        assertThatThrownBy(() -> request.recordAppointmentOutcome(held, USER, AFTER.plusSeconds(60)))
            .isInstanceOf(InvalidTransitionException.class);
        assertThatThrownBy(() -> request.scheduleAppointment(AppointmentTests.inPerson(AFTER.plus(1, ChronoUnit.DAYS)), USER, AFTER))
            .isInstanceOf(InvalidTransitionException.class);
    }

    @Test void notHeldAppointmentReturnsRequestToScheduleAndKeepsHistory() {
        var request = scheduledRequest();
        var firstNotHeld = new AppointmentOutcomeDetails(AppointmentOutcome.NON_SVOLTO,
            AppointmentNotHeldReason.PERSONA_NON_PRESENTATA, null);

        request.recordAppointmentOutcome(firstNotHeld, USER, AFTER);

        assertThat(request.getStatus()).isEqualTo(RequestStatus.ACCETTATA);
        assertThat(request.getAppointment()).isEmpty();
        assertThat(request.getNotHeldAppointments()).singleElement().satisfies(a -> {
            assertThat(a.isNotHeld()).isTrue();
            assertThat(a.getNotHeldReason()).isEqualTo(AppointmentNotHeldReason.PERSONA_NON_PRESENTATA);
        });

        Instant secondTime = AFTER.plus(2, ChronoUnit.DAYS);
        request.scheduleAppointment(AppointmentTests.inPerson(secondTime), USER, AFTER);
        assertThat(request.getAppointment()).hasValueSatisfying(a -> {
            assertThat(a.getStartsAt()).isEqualTo(secondTime);
            assertThat(a.hasOutcome()).isFalse();
        });

        Instant afterSecond = secondTime.plus(1, ChronoUnit.HOURS);
        request.recordAppointmentOutcome(new AppointmentOutcomeDetails(AppointmentOutcome.NON_SVOLTO,
            AppointmentNotHeldReason.ALTRO, "Imprevisto della sede"), USER, afterSecond);
        assertThat(request.getAppointment()).isEmpty();
        assertThat(request.getNotHeldAppointments()).hasSize(2)
            .extracting(Appointment::getStartsAt, Appointment::getNotHeldReason)
            .containsExactly(
                tuple(secondTime, AppointmentNotHeldReason.ALTRO),
                tuple(FUTURE, AppointmentNotHeldReason.PERSONA_NON_PRESENTATA));

        Instant thirdTime = afterSecond.plus(2, ChronoUnit.DAYS);
        request.scheduleAppointment(AppointmentTests.inPerson(thirdTime), USER, afterSecond);
        request.recordAppointmentOutcome(new AppointmentOutcomeDetails(AppointmentOutcome.SVOLTO, null, null),
            USER, thirdTime.plus(1, ChronoUnit.HOURS));
        assertThat(request.getAppointment()).hasValueSatisfying(a -> assertThat(a.isHeld()).isTrue());
        assertThat(request.getNotHeldAppointments()).hasSize(2);
    }
}
