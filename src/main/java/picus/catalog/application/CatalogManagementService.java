package picus.catalog.application;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.domain.Measure;
import picus.catalog.domain.MeasureRepository;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;

/**
 * Gestione del catalogo da parte del Banco (US-04): inserimento, modifica e disattivazione delle misure.
 *
 * <p>Non fa parte del contratto {@code catalog.api}: gli altri moduli leggono il catalogo solo tramite
 * {@link picus.catalog.api.CatalogQueryService}. Il ruolo è verificato anche qui, oltre che sull'URL,
 * come per la consultazione Banco di {@code providers}.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogManagementService {

    private final MeasureRepository repository;
    private final IdentityQueryService identityQueryService;

    public List<MeasureManagementView> managementMeasures() {
        requireBanco();
        return repository.findAllByOrderByNameAsc().stream().map(MeasureManagementView::from).toList();
    }

    public MeasureManagementView findForManagement(UUID measureId) {
        requireBanco();
        return MeasureManagementView.from(load(measureId));
    }

    @Transactional
    public MeasureManagementView createMeasure(String name, String description, String typology) {
        String actor = requireBanco();
        String normalizedName = requireText(name, "nome");
        if (repository.existsByNameIgnoreCase(normalizedName)) {
            throw new DuplicateMeasureNameException(normalizedName);
        }
        Measure measure = new Measure(normalizedName, normalizeDescription(description), typology, true, actor);
        return MeasureManagementView.from(repository.save(measure));
    }

    @Transactional
    public MeasureManagementView updateMeasure(UUID measureId, String description, String typology) {
        String actor = requireBanco();
        Measure measure = load(measureId);
        measure.updateDetails(normalizeDescription(description), typology, actor);
        return MeasureManagementView.from(repository.save(measure));
    }

    @Transactional
    public void deactivateMeasure(UUID measureId) {
        String actor = requireBanco();
        Measure measure = load(measureId);
        measure.deactivate(actor);
        repository.save(measure);
    }

    @Transactional
    public void reactivateMeasure(UUID measureId) {
        String actor = requireBanco();
        Measure measure = load(measureId);
        measure.reactivate(actor);
        repository.save(measure);
    }

    private String requireBanco() {
        CurrentUser currentUser = identityQueryService.currentUser();
        if (currentUser == null || currentUser.role() != UserRole.OPERATORE_BANCO) {
            throw new AccessDeniedException("Gestione del catalogo consentita solo al Banco");
        }
        return currentUser.username();
    }

    private Measure load(UUID measureId) {
        return repository.findById(measureId).orElseThrow(() -> new MeasureNotFoundException(measureId));
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " obbligatorio");
        }
        return value.trim();
    }

    private static String normalizeDescription(String description) {
        return description == null ? "" : description.trim();
    }
}
