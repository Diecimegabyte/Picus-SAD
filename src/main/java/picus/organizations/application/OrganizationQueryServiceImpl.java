package picus.organizations.application;

import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationType;
import picus.organizations.api.OrganizationView;
import picus.organizations.domain.Organization;
import picus.organizations.domain.OrganizationRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class OrganizationQueryServiceImpl implements OrganizationQueryService {

    private final OrganizationRepository organizations;

    @Override
    public Optional<OrganizationView> findById(UUID organizationId) {
        if (organizationId == null) {
            return Optional.empty();
        }

        return organizations.findById(organizationId)
            .map(OrganizationQueryServiceImpl::view);
    }

    @Override
    public boolean exists(UUID organizationId) {
        return organizationId != null
            && organizations.existsById(organizationId);
    }

    private static OrganizationView view(Organization organization) {
        return new OrganizationView(
            organization.getId(),
            organization.getName(),
            organization.getMunicipality(),
            OrganizationType.valueOf(organization.getType().name())
        );
    }
}