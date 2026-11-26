package picus.reporting.web;

import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import picus.reporting.domain.ReportingQuarter;

/**
 * Utilità condivisa dai controller di {@code reporting} per il parsing del trimestre e l'elenco selezionabile.
 */
final class ReportingQuarterSupport {

    static final int RECENT_QUARTER_COUNT = 6;

    private ReportingQuarterSupport() {
    }

    static ReportingQuarter parseQuarterOr400(String quarter, ReportingQuarter currentQuarter) {
        if (quarter == null || quarter.isBlank()) {
            return currentQuarter;
        }
        try {
            return ReportingQuarter.parse(quarter);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trimestre non valido.");
        }
    }

    static List<ReportingQuarter> selectableQuarters(
            ReportingQuarter selectedQuarter, ReportingQuarter currentQuarter) {
        List<ReportingQuarter> quarters = new ArrayList<>(
                ReportingQuarter.recentQuarters(currentQuarter, RECENT_QUARTER_COUNT));
        if (!quarters.contains(selectedQuarter)) {
            quarters.add(selectedQuarter);
            quarters.sort((a, b) -> b.compareTo(a));
        }
        return List.copyOf(quarters);
    }
}
