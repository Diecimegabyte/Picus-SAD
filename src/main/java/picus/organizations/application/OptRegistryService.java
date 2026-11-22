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

    @Override
    @Transactional
    public UUID registerOpt(String name, String municipality, String address, String taxCode, String contactPerson) {
        Organization organization = organizations.save(
            new Organization(name, municipality, address, taxCode, contactPerson, OrganizationKind.OPT));
        log.info("OPT {} registrata da {}", organization.getId(), currentUsername());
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
            organization.getAddress(),
            organization.getTaxCode(),
            organization.getContactPerson(),
            organization.getCategory(),
            organization.getUpdatedBy(),
            organization.getUpdatedAt());
    }

    /**
     * Modifica l'anagrafica di una OPT e registra autore e data della modifica (QS-02).
     *
     * @param organizationId identificativo dell'OPT
     * @param name ragione sociale
     * @param municipality comune
     * @param address indirizzo
     * @param taxCode codice fiscale
     * @param contactPerson referente
     * @throws OrganizationNotFoundException se l'OPT non esiste
     * @throws IllegalArgumentException se un dato obbligatorio manca
     */
    @Transactional
    public void update(UUID organizationId, String name, String municipality, String address, String taxCode,
            String contactPerson) {
        update(organizationId, name, municipality, address, taxCode, contactPerson, findOpt(organizationId).getCategory());
    }

    /**
     * Modifica l'anagrafica di una OPT, compresa la tipologia usata dai gruppi di destinatari (US-24, AC 2).
     *
     * @param organizationId identificativo dell'OPT
     * @param name ragione sociale
     * @param municipality comune
     * @param address indirizzo
     * @param taxCode codice fiscale
     * @param contactPerson referente
     * @param category tipologia (es. Parrocchia, Comune, Protezione Civile), vuota per toglierla
     * @throws OrganizationNotFoundException se l'OPT non esiste
     * @throws IllegalArgumentException se un dato obbligatorio manca
     */
    @Transactional
    public void update(UUID organizationId, String name, String municipality, String address, String taxCode,
            String contactPerson, String category) {
        Organization organization = findOpt(organizationId);
        String actor = currentUsername();
        organization.update(name, municipality, address, taxCode, contactPerson, actor, Instant.now());
        organization.changeCategory(category);
        organizations.save(organization);
        log.info("Anagrafica dell'OPT {} modificata da {}", organizationId, actor);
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
