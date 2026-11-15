package picus.organizations.application;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationType;
import picus.organizations.api.OrganizationView;

/** Anagrafica fittizia delle due OPT del seed; nessuna gestione account o anagrafiche reali. */
@Service
class DemoOrganizationQueryService implements OrganizationQueryService {
    private static final Map<UUID, OrganizationView> ORGANIZATIONS = Map.of(
        UUID.fromString("11111111-1111-1111-1111-111111111111"),
        new OrganizationView(UUID.fromString("11111111-1111-1111-1111-111111111111"),
            "OPT Alpha", "Comune demo", OrganizationType.OPT),
        UUID.fromString("22222222-2222-2222-2222-222222222222"),
        new OrganizationView(UUID.fromString("22222222-2222-2222-2222-222222222222"),
            "OPT Beta", "Comune demo", OrganizationType.OPT));

    @Override
    public Optional<OrganizationView> findById(UUID organizationId) {
        return Optional.ofNullable(organizationId == null ? null : ORGANIZATIONS.get(organizationId));
    }

    @Override
    public boolean exists(UUID organizationId) {
        return findById(organizationId).isPresent();
    }
}
