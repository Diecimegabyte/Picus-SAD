package picus.requests.application;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;
import picus.requests.api.OrganizationRequestCountView;
import picus.requests.api.RequestStatisticsQueryService;
import picus.requests.domain.ServiceRequestRepository;

/** Conteggi per il riepilogo trimestrale: solo il Banco, che vede le richieste di tutte le OPT. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class RequestStatisticsQueryServiceImpl implements RequestStatisticsQueryService {
    private final IdentityQueryService identity;
    private final ServiceRequestRepository requests;

    @Override
    public List<OrganizationRequestCountView> countByOrganization(Instant from, Instant to) {
        requireBanco();
        Map<UUID, Long> created = requests.countCreatedByOrganization(from, to);
        Map<UUID, Long> accepted = requests.countAcceptedByOrganization(from, to);
        return Stream.concat(created.keySet().stream(), accepted.keySet().stream()).distinct()
            .map(organizationId -> new OrganizationRequestCountView(organizationId,
                created.getOrDefault(organizationId, 0L), accepted.getOrDefault(organizationId, 0L)))
            .toList();
    }

    private void requireBanco() {
        CurrentUser user = identity.currentUser();
        if (user.role() != UserRole.OPERATORE_BANCO) {
            throw new AccessDeniedException("Operazione consentita solo all'Operatore del Banco.");
        }
    }
}
