package picus.requests.application;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.MonthDay;
import java.util.Set;

/**
 * Giorni lavorativi del calendario italiano: dal lunedì al venerdì, tolte le feste nazionali e il lunedì di Pasqua.
 * Il santo patrono non è compreso, perché cambia da comune a comune (US-29).
 */
final class WorkingDays {

    private static final Set<MonthDay> NATIONAL_HOLIDAYS = Set.of(
        MonthDay.of(1, 1), MonthDay.of(1, 6), MonthDay.of(4, 25), MonthDay.of(5, 1), MonthDay.of(6, 2),
        MonthDay.of(8, 15), MonthDay.of(11, 1), MonthDay.of(12, 8), MonthDay.of(12, 25), MonthDay.of(12, 26));

    private WorkingDays() { }

    static boolean isWorkingDay(LocalDate day) {
        DayOfWeek weekday = day.getDayOfWeek();
        if (weekday == DayOfWeek.SATURDAY || weekday == DayOfWeek.SUNDAY) { return false; }
        return !NATIONAL_HOLIDAYS.contains(MonthDay.from(day)) && !day.equals(easter(day.getYear()).plusDays(1));
    }

    /**
     * Il giorno lavorativo che chiude {@code count} giorni lavorativi interi dopo {@code start}, escluso {@code start}.
     * Con una proposta di lunedì e {@code count} 3 è il giovedì.
     */
    static LocalDate plusWorkingDays(LocalDate start, int count) {
        LocalDate day = start;
        for (int found = 0; found < count; ) {
            day = day.plusDays(1);
            if (isWorkingDay(day)) { found++; }
        }
        return day;
    }

    /** Domenica di Pasqua del calendario gregoriano (algoritmo anonimo di Meeus/Jones/Butcher). */
    static LocalDate easter(int year) {
        int a = year % 19;
        int b = year / 100;
        int c = year % 100;
        int d = b / 4;
        int e = b % 4;
        int f = (b + 8) / 25;
        int g = (b - f + 1) / 3;
        int h = (19 * a + b - d - g + 15) % 30;
        int i = c / 4;
        int k = c % 4;
        int l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451;
        int month = (h + l - 7 * m + 114) / 31;
        int day = (h + l - 7 * m + 114) % 31 + 1;
        return LocalDate.of(year, month, day);
    }
}
