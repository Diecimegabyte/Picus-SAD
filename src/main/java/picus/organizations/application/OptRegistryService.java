package picus.organizations.application;

import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
 * Gestione dell'anagrafica delle OPT da parte dell'Amministratore Account (US-01).
 *
 * <p>Ogni metodo richiede il ruolo Amministratore Account (criterio 5, QS-02), anche se le pagine
 * {@code /admin/**} sono già protette per ruolo. Le modifiche registrano autore e data.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('AMMINISTRATORE_ACCOUNT')")
public class OptRegistryService implements OrganizationAdministrationService {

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

    /**
     * Restituisce l'anagrafica di una OPT, per il form di modifica.
     *
     * @param organizationId identificativo dell'OPT
     * @return l'anagrafica
     * @throws OrganizationNotFoundException se l'OPT non esiste
     */
    @Transactional(readOnly = true)
    public OptDetails details(UUID organizationId) {
        Organization organization = findOpt(organizationId);
        return new OptDetails(
                organization.getId(),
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

    /**
     * Modifica l'anagrafica di una OPT e registra autore e data della modifica (QS-02).
     *
     * @param organizationId identificativo dell'OPT
     * @param name ragione sociale
     * @param municipalityCode codice ISTAT del comune
     * @param address indirizzo
     * @param taxCode codice fiscale
     * @param contactPerson referente
     * @throws OrganizationNotFoundException se l'OPT non esiste
     * @throws IllegalArgumentException se un dato obbligatorio manca o il codice non è un comune della Campania
     */
    @Transactional
    public void update(UUID organizationId, String name, String municipalityCode, String address, String taxCode,
                       String contactPerson) {
        Organization organization = findOpt(organizationId);
        update(organizationId, name, municipalityCode, address, taxCode, contactPerson,
                organization.getContacts(), organization.getCategory());
    }

    /**
     * Modifica l'anagrafica di una OPT, compresa la tipologia usata dai gruppi di destinatari (US-24, AC 2).
     *
     * @param organizationId identificativo dell'OPT
     * @param name ragione sociale
     * @param municipalityCode codice ISTAT del comune
     * @param address indirizzo
     * @param taxCode codice fiscale
     * @param contactPerson referente
     * @param category tipologia (es. Parrocchia, Comune, Protezione Civile), vuota per toglierla
     * @throws OrganizationNotFoundException se l'OPT non esiste
     * @throws IllegalArgumentException se un dato obbligatorio manca o il codice non è un comune della Campania
     */
    @Transactional
    public void update(UUID organizationId, String name, String municipalityCode, String address, String taxCode,
                       String contactPerson, String category) {
        Organization organization = findOpt(organizationId);
        update(organizationId, name, municipalityCode, address, taxCode, contactPerson,
                organization.getContacts(), category);
    }

    /**
     * Modifica l'anagrafica completa di una OPT, inclusi contatti e tipologia (US-24, US-34).
     *
     * @param organizationId identificativo dell'OPT
     * @param name ragione sociale
     * @param municipalityCode codice ISTAT del comune
     * @param address indirizzo
     * @param taxCode codice fiscale
     * @param contactPerson referente
     * @param contacts contatti (telefono, email o PEC), vuoti per toglierli
     * @param category tipologia (es. Parrocchia, Comune, Protezione Civile), vuota per toglierla
     * @throws OrganizationNotFoundException se l'OPT non esiste
     * @throws IllegalArgumentException se un dato obbligatorio manca o il codice non è un comune della Campania
     */
    @Transactional
    public void update(UUID organizationId, String name, String municipalityCode, String address, String taxCode,
                       String contactPerson, String contacts, String category) {
        Organization organization = findOpt(organizationId);
        Municipality municipality = findMunicipality(municipalityCode);
        String actor = currentUsername();
        if (!organization.updateDetails(name, municipality.code(), municipality.name(), address, taxCode,
                contactPerson, contacts, category, actor, Instant.now())) {
            return;
        }
        organizations.save(organization);
        auditEvents.record(AuditEventType.OPT_MODIFICATA, actor, AuditTargetType.OPT,
                organization.getId().toString(), organization.getName());
        log.info("Anagrafica dell'OPT {} modificata", organizationId);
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

    /** Lo username canonico dell'utente autenticato: è il nome del principal (ADR-005). */
    private static String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            throw new AuthenticationCredentialsNotFoundException("Nessun utente autenticato");
        }
        return authentication.getName();
    }
}