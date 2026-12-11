package picus.organizations.application;

import jakarta.persistence.OptimisticLockException;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.audit.api.AuditEventRecorder;
import picus.audit.api.AuditEventType;
import picus.audit.api.AuditTargetType;
import picus.organizations.api.Municipality;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.api.OrganizationAdministrationService;
import picus.organizations.domain.Organization;
import picus.organizations.domain.OrganizationKind;
import picus.organizations.domain.OrganizationRepository;

/**
 * Gestione dell'anagrafica delle OPT da parte dell'Amministratore Account (US-01, US-34).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('AMMINISTRATORE_ACCOUNT')")
public class OptRegistryService implements OrganizationAdministrationService {

    private static final String CONCURRENT_UPDATE_MESSAGE =
            "L'anagrafica dell'OPT è stata aggiornata nel frattempo. Ricarica i dati aggiornati prima di salvare.";

    private final OrganizationRepository organizations;
    private final MunicipalityDirectory municipalities;
    private final AuditEventRecorder auditEvents;

    @Override
    @Transactional
    public UUID registerOpt(String name, String municipalityCode, String address, String taxCode,
                            String contactPerson) {
        Municipality municipality = findMunicipality(municipalityCode);
        String actor = currentUsername();
        Organization organization = organizations.save(new Organization(name, municipality.code(), municipality.name(),
                address, taxCode, contactPerson, OrganizationKind.OPT));
        auditEvents.record(AuditEventType.OPT_REGISTRATA, actor, AuditTargetType.OPT,
                organization.getId().toString(), organization.getName());
        log.info("OPT {} registrata", organization.getId());
        return organization.getId();
    }

    @Transactional(readOnly = true)
    public OptDetails details(UUID organizationId) {
        Organization organization = findOpt(organizationId);
        return new OptDetails(
                organization.getId(),
                organization.getVersion(),
                organization.getName(),
                organization.getMunicipality(),
                organization.getMunicipalityCode(),
                organization.getAddress(),
                organization.getTaxCode(),
                organization.getContactPerson(),
                organization.getContacts(),
                organization.getCategory(),
                organization.getUpdatedBy(),
                organization.getUpdatedAt());
    }

    @Transactional
    public void update(UUID organizationId, String name, String municipalityCode, String address, String taxCode,
                       String contactPerson) {
        Organization organization = findOptForUpdate(organizationId);
        updateInternal(organization, null, name, municipalityCode, address, taxCode, contactPerson,
                organization.getContacts(), organization.getCategory());
    }

    @Transactional
    public void update(UUID organizationId, String name, String municipalityCode, String address, String taxCode,
                       String contactPerson, String category) {
        Organization organization = findOptForUpdate(organizationId);
        updateInternal(organization, null, name, municipalityCode, address, taxCode, contactPerson,
                organization.getContacts(), category);
    }

    @Transactional
    public void update(UUID organizationId, String name, String municipalityCode, String address, String taxCode,
                       String contactPerson, String contacts, String category) {
        update(organizationId, null, name, municipalityCode, address, taxCode, contactPerson, contacts, category);
    }

    /**
     * Modifica l'anagrafica completa di una OPT verificando la versione letta dal form
     * per evitare la sovrascrittura di modifiche concorrenti o appena approvate (US-01, US-34).
     */
    @Transactional
    public void update(UUID organizationId, Long expectedVersion, String name, String municipalityCode,
                       String address, String taxCode, String contactPerson, String contacts, String category) {
        Organization organization = findOptForUpdate(organizationId);
        updateInternal(organization, expectedVersion, name, municipalityCode, address, taxCode,
                contactPerson, contacts, category);
    }

    private void updateInternal(Organization organization, Long expectedVersion, String name,
                                String municipalityCode, String address, String taxCode,
                                String contactPerson, String contacts, String category) {
        if (expectedVersion != null && !Objects.equals(organization.getVersion(), expectedVersion)) {
            throw new OrganizationConflictException(CONCURRENT_UPDATE_MESSAGE);
        }
        Municipality municipality = findMunicipality(municipalityCode);
        String actor = currentUsername();
        if (!organization.updateDetails(name, municipality.code(), municipality.name(), address, taxCode,
                contactPerson, contacts, category, actor, Instant.now())) {
            return;
        }
        try {
            organizations.save(organization);
        } catch (ObjectOptimisticLockingFailureException | OptimisticLockException e) {
            throw new OrganizationConflictException(CONCURRENT_UPDATE_MESSAGE, e);
        }
        auditEvents.record(AuditEventType.OPT_MODIFICATA, actor, AuditTargetType.OPT,
                organization.getId().toString(), organization.getName());
        log.info("Anagrafica dell'OPT {} modificata", organization.getId());
    }

    private Municipality findMunicipality(String code) {
        return municipalities.find(code)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Comune non valido: scegli un comune della Campania dall'elenco."));
    }

    private Organization findOpt(UUID organizationId) {
        return organizations.findById(organizationId)
                .filter(organization -> organization.getType() == OrganizationKind.OPT)
                .orElseThrow(OrganizationNotFoundException::new);
    }

    private Organization findOptForUpdate(UUID organizationId) {
        return organizations.findByIdForUpdate(organizationId)
                .filter(organization -> organization.getType() == OrganizationKind.OPT)
                .orElseThrow(OrganizationNotFoundException::new);
    }

    private static String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            throw new AuthenticationCredentialsNotFoundException("Nessun utente autenticato");
        }
        return authentication.getName();
    }
}