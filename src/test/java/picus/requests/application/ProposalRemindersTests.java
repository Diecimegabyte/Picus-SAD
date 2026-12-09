package picus.requests.application;

import static org.assertj.core.api.Assertions.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Soglia del promemoria delle proposte senza risposta (US-29, criteri 1, 2, 4 e 5). */
class ProposalRemindersTests {
    static final ZoneId ROME = ZoneId.of("Europe/Rome");
    final ProposalReminders reminders = new ProposalReminders(3, "http://localhost:8081/");

    static Instant at(String localDateTime) {
        return LocalDateTime.parse(localDateTime).atZone(ROME).toInstant();
    }

    @Test void aProposalBeyondTheThresholdIsToRemindOneWithinIsNot() {
        // Lunedì 30/11: martedì, mercoledì e giovedì sono i tre giorni lavorativi per rispondere.
        Instant monday = at("2026-11-30T10:00");
        assertThat(reminders.waitOf(monday, at("2026-12-03T18:00")).reminderDue()).isFalse();
        assertThat(reminders.waitOf(monday, at("2026-12-04T08:00")).reminderDue()).isTrue();
        assertThat(reminders.waitOf(monday, at("2026-12-01T09:00")).reminderFrom()).isEqualTo(LocalDate.of(2026, 12, 4));
    }

    @Test void weekendsAreNotWorkingDays() {
        Instant friday = at("2026-11-27T17:00");
        assertThat(reminders.waitOf(friday, at("2026-12-02T20:00")).reminderDue()).isFalse();
        assertThat(reminders.waitOf(friday, at("2026-12-03T08:00")).reminderDue()).isTrue();
    }

    @Test void nationalHolidaysAreNotWorkingDays() {
        // Martedì 8/12 è l'Immacolata: venerdì 4/12 conta lunedì 7, mercoledì 9 e giovedì 10.
        Instant friday = at("2026-12-04T11:00");
        assertThat(reminders.waitOf(friday, at("2026-12-10T12:00")).reminderDue()).isFalse();
        assertThat(reminders.waitOf(friday, at("2026-12-11T09:00")).reminderDue()).isTrue();
        assertThat(WorkingDays.isWorkingDay(LocalDate.of(2026, 12, 25))).isFalse();
        assertThat(WorkingDays.isWorkingDay(LocalDate.of(2026, 12, 9))).isTrue();
    }

    @Test void easterMondayIsNotAWorkingDay() {
        assertThat(WorkingDays.easter(2026)).isEqualTo(LocalDate.of(2026, 4, 5));
        assertThat(WorkingDays.easter(2027)).isEqualTo(LocalDate.of(2027, 3, 28));
        assertThat(WorkingDays.isWorkingDay(LocalDate.of(2026, 4, 6))).isFalse();
        assertThat(WorkingDays.isWorkingDay(LocalDate.of(2026, 4, 7))).isTrue();
    }

    @Test void theThresholdIsConfigurable() {
        ProposalReminders oneDay = new ProposalReminders(1, "http://localhost:8081");
        Instant monday = at("2026-11-30T10:00");
        assertThat(oneDay.waitOf(monday, at("2026-12-01T18:00")).reminderDue()).isFalse();
        assertThat(oneDay.waitOf(monday, at("2026-12-02T08:00")).reminderDue()).isTrue();
        assertThat(oneDay.waitOf(monday, at("2026-12-02T08:00")).thresholdWorkingDays()).isEqualTo(1);
        assertThatIllegalArgumentException().isThrownBy(() -> new ProposalReminders(0, "http://localhost:8081"));
    }

    @Test void waitingDaysUseTheSameCountAsTheBancoList() {
        Instant proposed = at("2026-11-30T10:00");
        assertThat(reminders.waitOf(proposed, at("2026-11-30T20:00")).waitingLabel()).isEqualTo("in attesa da meno di un giorno");
        assertThat(reminders.waitOf(proposed, at("2026-12-01T11:00")).waitingLabel()).isEqualTo("in attesa da 1 giorno");
        assertThat(reminders.waitOf(proposed, at("2026-12-04T11:00")).waitingLabel()).isEqualTo("in attesa da 4 giorni");
        assertThat(reminders.waitOf(proposed, at("2026-11-29T11:00")).waitingDays()).isZero();
    }

    @Test void theReminderForAnOptCarriesOnlyNumberMeasureAndLink() {
        UUID opt = UUID.randomUUID();
        ProposalReminderDraft draft = reminders.draft("00042", "Tutela legale", opt, null);

        assertThat(draft.audience()).isEqualTo("OPT_SCELTE");
        assertThat(draft.recipientId()).isEqualTo(opt);
        assertThat(draft.title()).isEqualTo("Promemoria: proposta per la pratica 00042 in attesa di risposta");
        assertThat(draft.content()).contains("00042", "Tutela legale", "http://localhost:8081/opt/proposals")
            .doesNotContain("//opt");
    }

    @Test void theReminderForAnOperatorPointsToTheOperatorArea() {
        UUID account = UUID.randomUUID();
        ProposalReminderDraft draft = reminders.draft("00042", "Tutela legale", null, account);

        assertThat(draft.audience()).isEqualTo("OPERATORI_SCELTI");
        assertThat(draft.recipientId()).isEqualTo(account);
        assertThat(draft.content()).contains("http://localhost:8081/operatore/proposals");
    }

    @Test void aCandidateWithoutAccountGetsNoReminder() {
        assertThat(reminders.draft("00042", "Tutela legale", null, null)).isNull();
    }
}
