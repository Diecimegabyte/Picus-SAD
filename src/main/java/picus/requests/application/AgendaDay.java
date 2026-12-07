package picus.requests.application;

import java.time.LocalDate;
import java.util.List;

/** Gli appuntamenti di un giorno, in ora italiana. */
public record AgendaDay(LocalDate day, List<AgendaEntry> entries) { }
