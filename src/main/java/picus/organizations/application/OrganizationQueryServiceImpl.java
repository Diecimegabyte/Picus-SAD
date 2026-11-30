package picus.organizations.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationType;
import picus.organizations.api.OrganizationView;
import picus.organizations.domain.Organization;
import picus.organizations.domain.OrganizationKind;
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

    @Override
    public boolean existsOptByTaxCode(String taxCode) {
        return taxCode != null
            && organizations.existsByTaxCodeAndType(taxCode, OrganizationKind.OPT);
    }

    @Override
    public List<OrganizationView> findAllOpts() {
        return organizations.findAllByType(OrganizationKind.OPT).stream()
            .map(OrganizationQueryServiceImpl::view)
            .toList();
    }

    private static OrganizationView view(Organization organization) {
        return new OrganizationView(
            organization.getId(),
            organization.getName(),
            organization.getMunicipality(),
            organizationType(organization.getType()),
            organization.getMunicipalityCode(),
            organization.getCategory()
        );
    }

    /** Switch senza default: un nuovo tipo interno non compila finché non ha un tipo pubblico. */
    private static OrganizationType organizationType(OrganizationKind kind) {
        return switch (kind) {
            case BANCO -> OrganizationType.BANCO;
            case OPT -> OrganizationType.OPT;
        };
    }
}