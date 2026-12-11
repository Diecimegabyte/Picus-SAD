package picus.requests.application;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.CurrentUser;
import picus.identity.api.UserRole;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationView;
import picus.requests.domain.Appointment;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

/**
 * Agenda degli appuntamenti di OPT e Operatori pagati dal Banco (US-39, US-41). Sola lettura: due query, una per
 * lato, con tutti gli appuntamenti già letti. Ognuno vede solo le richieste della sua OPT o dei suoi erogatori.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AgendaService {
    static final ZoneId ROME = ZoneId.of("Europe/Rome");
    private final ServiceRequestRepository requests;
    private final RequestService access;
    private final OrganizationQueryService organizations;

    /**
     * @param requested {@code null} per tutti gli appuntamenti; un lato solo se l'OPT filtra
     * @param now istante che separa futuri e passati
     */
    public Agenda agenda(AgendaSide requested, Instant now) {
        CurrentUser user = access.currentCandidate();
        boolean bothSides = user.role() == UserRole.OPERATORE_OPT;
        // L'operatore eroga soltanto: il filtro vale solo per l'OPT.
        AgendaSide side = bothSides ? requested : null;
        List<AgendaEntry> entries = new ArrayList<>();
        Set<UUID> seenRequests = new HashSet<>();
        if (side != AgendaSide.RICHIESTO) {
            List<UUID> providerIds = access.answerableProviderIds(user);
            if (!providerIds.isEmpty()) {
                Function<UUID, String> requesterName = cached(id -> organizations.findById(id)
                    .map(OrganizationView::name).orElse("OPT non presente nell'anagrafica"));
                for (ServiceRequest request : requests.findAcceptedByProvidersWithAppointment(providerIds)) {
                    seenRequests.add(request.getId());
                    addEntries(entries, request, AgendaSide.EROGO,
                        requesterName.apply(request.getOrganizationId()));
                }
            }
        }
        if (bothSides && side != AgendaSide.EROGO) {
            for (ServiceRequest request : requests.findAcceptedOfOrganizationWithAppointment(user.organizationId())) {
                // Se la OPT eroga una sua richiesta conta il lato di chi la eroga: è lui che deve presentarsi.
                if (seenRequests.add(request.getId())) {
                    addEntries(entries, request, AgendaSide.RICHIESTO,
                        request.acceptedProviderId().map(access::providerNameOf).orElse("—"));
                }
            }
        }
        return split(entries, now, bothSides);
    }

    private void addEntries(List<AgendaEntry> entries, ServiceRequest request, AgendaSide side, String counterpart) {
        String reference = RequestReference.format(request.getNumber());
        String measure = access.measureNameOf(request);
        if (request.getAppointment().isEmpty()) {
            entries.add(new AgendaEntry(request.getId(), reference, measure, side, counterpart, null));
        }
        for (Appointment appointment : request.getAppointments()) {
            entries.add(new AgendaEntry(request.getId(), reference, measure, side, counterpart,
                AppointmentView.of(appointment)));
        }
    }

    /** «Da fissare» solo per chi eroga: per chi ha chiesto l'appuntamento lo fissa l'altra parte (criterio 5). */
    private static Agenda split(List<AgendaEntry> entries, Instant now, boolean bothSides) {
        List<AgendaEntry> toSchedule = entries.stream()
            .filter(e -> e.appointment() == null && e.side() == AgendaSide.EROGO)
            .sorted(Comparator.comparing(AgendaEntry::reference)).toList();
        Comparator<AgendaEntry> byTime = Comparator.comparing(e -> e.appointment().startsAt());
        List<AgendaEntry> upcoming = entries.stream()
            .filter(e -> e.appointment() != null && !e.appointment().startsAt().isBefore(now))
            .sorted(byTime).toList();
        List<AgendaEntry> past = entries.stream()
            .filter(e -> e.appointment() != null && e.appointment().startsAt().isBefore(now))
            .sorted(byTime.reversed()).toList();
        return new Agenda(toSchedule, byDay(upcoming), byDay(past), bothSides);
    }

    private static List<AgendaDay> byDay(List<AgendaEntry> sorted) {
        Map<LocalDate, List<AgendaEntry>> days = new LinkedHashMap<>();
        for (AgendaEntry entry : sorted) {
            days.computeIfAbsent(LocalDate.ofInstant(entry.appointment().startsAt(), ROME), d -> new ArrayList<>())
                .add(entry);
        }
        return days.entrySet().stream().map(day -> new AgendaDay(day.getKey(), List.copyOf(day.getValue()))).toList();
    }

    private static <K, V> Function<K, V> cached(Function<K, V> lookup) {
        Map<K, V> cache = new HashMap<>();
        return key -> cache.computeIfAbsent(key, lookup);
    }
}
