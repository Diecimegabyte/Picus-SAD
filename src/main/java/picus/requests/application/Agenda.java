package picus.requests.application;

import java.util.List;

/**
 * Agenda dell'utente (US-39).
 *
 * @param toSchedule richieste accettate senza appuntamento che l'utente deve fissare, dalla più vecchia
 * @param upcoming appuntamenti futuri per giorno, dal più vicino
 * @param past appuntamenti passati per giorno, dal più recente
 * @param bothSides {@code true} per l'OPT, che può erogare e richiedere: la pagina mostra il filtro
 */
public record Agenda(List<AgendaEntry> toSchedule, List<AgendaDay> upcoming, List<AgendaDay> past,
                     boolean bothSides) { }
