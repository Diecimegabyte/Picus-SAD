package picus.requests.domain;

import static org.assertj.core.api.Assertions.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Regole dell'appuntamento fissato all'accettazione (US-36): campi per modalità, data futura, atomicità. */
class AppointmentTests {
    static final Instant NOW = Instant.parse("2026-12-06T10:00:00Z");
    static final Instant TOMORROW = NOW.plus(1, ChronoUnit.DAYS);
    static final UUID PROVIDER = UUID.randomUUID();
    static final UUID USER = UUID.randomUUID();

    static AppointmentDetails inPerson(Instant at) {
        return new AppointmentDetails(at, AppointmentMode.IN_PRESENZA, " Via Roma 1, Salerno ", "Sportello accoglienza", "https://ignorato.example");
    }

    static ServiceRequest withPendingProposal() {
        var request = new ServiceRequest(UUID.randomUUID(), UUID.randomUUID(), RecipientType.SINGOLO, "Bisogno di sostegno");
        request.takeCharge();
        request.proposeToProvider(PROVIDER);
        return request;
    }

    static InvalidAppointmentException invalid(Runnable action) {
        return catchThrowableOfType(InvalidAppointmentException.class, action::run);
    }

    @Test void inPersonKeepsPlaceAndContactAndDropsTheLink() {
        var details = inPerson(TOMORROW);
        assertThat(details.place()).isEqualTo("Via Roma 1, Salerno");
        assertThat(details.contactPerson()).isEqualTo("Sportello accoglienza");
        assertThat(details.videoLink()).isNull();
    }

    @Test void remoteKeepsOnlyAnHttpsLink() {
        var details = new AppointmentDetails(TOMORROW, AppointmentMode.A_DISTANZA, "Sede", "Referente", " https://meet.example.org/abc ");
        assertThat(details.videoLink()).isEqualTo("https://meet.example.org/abc");
        assertThat(details.place()).isNull();
        assertThat(details.contactPerson()).isNull();
    }

    @Test void eachModeRequiresItsFields() {
        assertThat(invalid(() -> new AppointmentDetails(TOMORROW, AppointmentMode.IN_PRESENZA, " ", "Referente", null)).getField())
            .isEqualTo("place");
        assertThat(invalid(() -> new AppointmentDetails(TOMORROW, AppointmentMode.IN_PRESENZA, "Sede", null, null)).getField())
            .isEqualTo("contactPerson");
        assertThat(invalid(() -> new AppointmentDetails(TOMORROW, AppointmentMode.A_DISTANZA, "Sede", "Referente", "")).getField())
            .isEqualTo("videoLink");
        assertThat(invalid(() -> new AppointmentDetails(null, AppointmentMode.A_DISTANZA, null, null, "https://a.example")).getField())
            .isEqualTo("date");
        assertThat(invalid(() -> new AppointmentDetails(TOMORROW, null, "Sede", "Referente", null)).getField())
            .isEqualTo("mode");
    }

    @Test void linkMustBeACompleteHttpsAddress() {
        for (String link : new String[] {"http://meet.example.org/abc", "https://", "meet.example.org", "javascript:alert(1)",
                "https://" + "a".repeat(AppointmentDetails.LINK_MAX)}) {
            assertThat(invalid(() -> new AppointmentDetails(TOMORROW, AppointmentMode.A_DISTANZA, null, null, link)).getField())
                .as(link).isEqualTo("videoLink");
        }
    }

    @Test void freeTextRejectsFiscalCodesAndTooLongValues() {
        assertThat(invalid(() -> new AppointmentDetails(TOMORROW, AppointmentMode.IN_PRESENZA, "Sede", "RSSMRA85T10A562S", null))
            .getMessage()).contains("codici fiscali");
        var link = invalid(() -> new AppointmentDetails(TOMORROW, AppointmentMode.A_DISTANZA, null, null,
            "https://meet.example.org/room?assistito=RSSMRA85T10A562S"));
        assertThat(link.getField()).isEqualTo("videoLink");
        assertThat(link.getMessage()).contains("codici fiscali");
        assertThat(invalid(() -> new AppointmentDetails(TOMORROW, AppointmentMode.IN_PRESENZA,
            "x".repeat(AppointmentDetails.PLACE_MAX + 1), "Referente", null)).getField()).isEqualTo("place");
    }

    @Test void acceptanceSavesTheAppointmentOfTheProposedProvider() {
        var request = withPendingProposal();
        request.recordAcceptance(request.getPendingProposalId(), inPerson(TOMORROW), USER, NOW);

        assertThat(request.getStatus()).isEqualTo(RequestStatus.ACCETTATA);
        assertThat(request.getAppointment()).hasValueSatisfying(appointment -> {
            assertThat(appointment.getProviderId()).isEqualTo(PROVIDER);
            assertThat(appointment.getStartsAt()).isEqualTo(TOMORROW);
            assertThat(appointment.getCreatedBy()).isEqualTo(USER);
        });
    }

    @Test void pastAppointmentLeavesProposalAndRequestUntouched() {
        var request = withPendingProposal();
        UUID proposal = request.getPendingProposalId();

        assertThat(invalid(() -> request.recordAcceptance(proposal, inPerson(NOW), USER, NOW)).getField()).isEqualTo("date");
        assertThat(request.getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        assertThat(request.getPendingProposalId()).isEqualTo(proposal);
        assertThat(request.getProposals().getFirst().getStatus()).isEqualTo(ProposalStatus.PENDING);
        assertThat(request.getAppointment()).isEmpty();
    }

    @Test void acceptedRequestWithoutAppointmentCanScheduleOnlyOnce() {
        var request = withPendingProposal();
        request.recordAcceptance(request.getPendingProposalId());
        assertThat(request.getAppointment()).isEmpty();

        request.scheduleAppointment(inPerson(TOMORROW), USER, NOW);
        assertThat(request.getAppointment()).map(Appointment::getProviderId).hasValue(PROVIDER);
        assertThatThrownBy(() -> request.scheduleAppointment(inPerson(TOMORROW), USER, NOW))
            .isInstanceOf(InvalidTransitionException.class);
    }

    @Test void onlyAcceptedRequestsCanSchedule() {
        var request = withPendingProposal();
        assertThatThrownBy(() -> request.scheduleAppointment(inPerson(TOMORROW), USER, NOW))
            .isInstanceOf(InvalidTransitionException.class);
        assertThat(request.acceptedProviderId()).isEmpty();
    }

    @Test void acceptedRequestCanMoveFutureAppointmentAndKeepHistory() {
        var request = withPendingProposal();
        request.recordAcceptance(request.getPendingProposalId());
        request.scheduleAppointment(inPerson(TOMORROW), USER, NOW);
        AppointmentDetails moved = new AppointmentDetails(NOW.plus(2, ChronoUnit.DAYS),
            AppointmentMode.A_DISTANZA, null, null, "https://meet.example.org/spostato");

        request.moveAppointment(moved, USER, "operatore-banco", NOW);

        assertThat(request.getAppointment()).hasValueSatisfying(appointment -> {
            assertThat(appointment.getStartsAt()).isEqualTo(moved.startsAt());
            assertThat(appointment.getMode()).isEqualTo(AppointmentMode.A_DISTANZA);
            assertThat(appointment.getVideoLink()).isEqualTo("https://meet.example.org/spostato");
        });
        assertThat(request.getAppointmentChanges()).singleElement()
            .satisfies(change -> {
                assertThat(change.getAction()).isEqualTo(AppointmentChange.Action.SPOSTATO);
                assertThat(change.getChangedByName()).isEqualTo("operatore-banco");
                assertThat(change.getOldStartsAt()).isEqualTo(TOMORROW);
                assertThat(change.getNewStartsAt()).isEqualTo(moved.startsAt());
            });
    }

    @Test void cancellationReturnsAcceptedRequestToToScheduleAndKeepsReasonInHistory() {
        var request = withPendingProposal();
        request.recordAcceptance(request.getPendingProposalId());
        request.scheduleAppointment(inPerson(TOMORROW), USER, NOW);

        request.cancelAppointment("L'erogatore ha avuto un imprevisto.", USER, "operatore-banco", NOW);

        assertThat(request.getStatus()).isEqualTo(RequestStatus.ACCETTATA);
        assertThat(request.getAppointment()).isEmpty();
        assertThat(request.acceptedProviderId()).hasValue(PROVIDER);
        assertThat(request.getAppointmentChanges()).singleElement()
            .satisfies(change -> {
                assertThat(change.getAction()).isEqualTo(AppointmentChange.Action.ANNULLATO);
                assertThat(change.getReason()).isEqualTo("L'erogatore ha avuto un imprevisto.");
            });
    }

    @Test void pastAppointmentCannotMoveOrCancelAndReasonHasLimit() {
        var request = withPendingProposal();
        request.recordAcceptance(request.getPendingProposalId());
        request.scheduleAppointment(inPerson(NOW.plus(1, ChronoUnit.HOURS)), USER, NOW);
        Instant past = NOW.plus(2, ChronoUnit.HOURS);

        assertThatThrownBy(() -> request.moveAppointment(inPerson(TOMORROW), USER, "operatore-banco", past))
            .isInstanceOf(InvalidTransitionException.class);
        assertThatThrownBy(() -> request.cancelAppointment("x".repeat(501), USER, "operatore-banco", NOW))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> request.cancelAppointment("Imprevisto", USER, "operatore-banco", past))
            .isInstanceOf(InvalidTransitionException.class);
        assertThat(request.getAppointment()).isPresent();
    }
}
