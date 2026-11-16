package picus.requests.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import picus.requests.api.RequestQueryService;
import picus.requests.api.RequestState;
import picus.requests.api.RequestView;
import picus.requests.domain.RequestStatus;
import picus.requests.domain.ServiceRequest;

/** Le firme API restano invariate; ogni lettura applica l'isolamento dell'OPT corrente. */
@Service
@RequiredArgsConstructor
class RequestQueryServiceImpl implements RequestQueryService {
    private final RequestService requests;

    @Override
    public Optional<RequestView> findById(UUID requestId) {
        return requests.findEntityForOpt(requestId).map(RequestQueryServiceImpl::view);
    }

    @Override
    public List<RequestView> findByRequestingOrganization(UUID organizationId) {
        return requests.entitiesForOpt(organizationId).stream().map(RequestQueryServiceImpl::view).toList();
    }

    private static RequestView view(ServiceRequest r) {
        return new RequestView(r.getId(), r.getOrganizationId(), r.getMeasureId(),
            requestState(r.getStatus()), r.getCreatedAt());
    }

    /** Switch senza default: un nuovo stato interno non compila finché non ha uno stato pubblico. */
    private static RequestState requestState(RequestStatus status) {
        return switch (status) {
            case INVIATA -> RequestState.INVIATA;
            case IN_LAVORAZIONE -> RequestState.IN_LAVORAZIONE;
            case ACCETTATA -> RequestState.ACCETTATA;
            case RIFIUTATA -> RequestState.RIFIUTATA;
        };
    }
}
