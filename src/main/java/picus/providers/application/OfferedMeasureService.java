package picus.providers.application;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationView;
import picus.providers.api.OfferedMeasureView;
import picus.providers.api.WeeklySlotView;
import picus.providers.domain.OfferedMeasure;
import picus.providers.domain.OfferedMeasureRepository;
import picus.providers.domain.Provider;
import picus.providers.domain.ProviderKind;
import picus.providers.domain.ProviderRepository;
import picus.providers.domain.WeeklySlot;

/**
 * Gestione dei casi d'uso relativi alle misure erogate dalle OPT e alla capacità (US-05).
 */
@Service
@RequiredArgsConstructor
public class OfferedMeasureService {

    private final OfferedMeasureRepository offeredMeasureRepository;
    private final CatalogQueryService catalogQueryService;
    private final IdentityQueryService identityQueryService;
    private final OrganizationQueryService organizations;
    private final ProviderRepository providers;

    /**
     * Dichiara o aggiorna la capacità di erogazione per una misura da parte dell'OPT autenticata.
     *
     * <p>L'identificativo dell'organizzazione è sempre ricavato dal contesto di sicurezza (QS-01).
     *
     * @param command comando contenente la misura e gli slot
     */
    @Transactional
    public void declareOfferedMeasure(DeclareOfferedMeasureCommand command) {
        UUID organizationId = requireOptOrganizationId();

        if (command == null || command.measureId() == null) {
            throw new IllegalArgumentException("La misura da erogare è obbligatoria");
        }
        if (command.slots() == null || command.slots().isEmpty()) {
            throw new IllegalArgumentException("La capacità di erogazione è obbligatoria: indicare almeno uno slot");
        }

        // Solo misure attive: quelle disattivate dal Banco (US-04) non sono più selezionabili.
        if (catalogQueryService.activeMeasures().stream().noneMatch(m -> m.id().equals(command.measureId()))) {
            throw new IllegalArgumentException("Misura non attiva a catalogo: " + command.measureId());
        }

        List<WeeklySlot> slots = toDomainSlots(command.slots());

        Optional<OfferedMeasure> existing = offeredMeasureRepository.findByOrganizationIdAndMeasureId(
            organizationId, command.measureId());

        if (existing.isPresent()) {
            OfferedMeasure offered = existing.get();
            offered.updateSlots(slots);
            offeredMeasureRepository.save(offered);
        } else {
            OfferedMeasure offered = new OfferedMeasure(organizationId, command.measureId(), slots);
            offeredMeasureRepository.save(offered);
        }
        ensureOptProvider(organizationId);
    }

    /** Ogni OPT che dichiara una misura ha un profilo erogatore, che la rende candidata (US-09). */
    private void ensureOptProvider(UUID organizationId) {
        boolean hasProfile = providers.findByOrganizationId(organizationId).stream()
            .anyMatch(provider -> provider.getKind() == ProviderKind.OPT_EROGATRICE);
        if (hasProfile) { return; }
        OrganizationView organization = organizations.findById(organizationId)
            .orElseThrow(() -> new IllegalStateException("Organizzazione non trovata: " + organizationId));
        providers.save(new Provider(UUID.randomUUID(), organization.name(), ProviderKind.OPT_EROGATRICE,
            organization.municipality(), Set.of(), organizationId, null));
    }

    /**
     * Rimuove una misura erogata dall'OPT autenticata.
     *
     * @param measureId identificativo della misura
     */
    @Transactional
    public void removeOfferedMeasure(UUID measureId) {
        if (measureId == null) {
            throw new IllegalArgumentException("L'identificativo della misura è obbligatorio");
        }
        UUID organizationId = requireOptOrganizationId();
        offeredMeasureRepository.deleteByOrganizationIdAndMeasureId(organizationId, measureId);
    }

    /**
     * Restituisce le misure erogate dall'OPT autenticata con i nomi delle misure denormalizzati.
     *
     * @return lista delle misure erogate dall'OPT corrente
     */
    @Transactional(readOnly = true)
    public List<OfferedMeasureView> myOfferedMeasures() {
        UUID organizationId = requireOptOrganizationId();
        return offeredMeasureRepository.findByOrganizationId(organizationId).stream()
            .map(this::toView)
            .toList();
    }

    /**
     * Restituisce una misura erogata dell'OPT autenticata, se dichiarata.
     *
     * @param measureId identificativo della misura
     * @return la misura, o vuoto se l'OPT non la eroga
     */
    @Transactional(readOnly = true)
    public Optional<OfferedMeasureView> findMine(UUID measureId) {
        UUID organizationId = requireOptOrganizationId();
        return offeredMeasureRepository.findByOrganizationIdAndMeasureId(organizationId, measureId).map(this::toView);
    }

    /** Consulta tutte le dichiarazioni: ruolo verificato prima della lettura globale. */
    @Transactional(readOnly = true)
    public List<BancoOfferedMeasureView> listForBanco() {
        CurrentUser currentUser = identityQueryService.currentUser();
        if (currentUser == null || currentUser.role() != UserRole.OPERATORE_BANCO) {
            throw new AccessDeniedException("Consultazione consentita solo al Banco");
        }
        return offeredMeasureRepository.findAllForBanco().stream().map(offered -> {
            OfferedMeasureView view = toView(offered);
            Optional<OrganizationView> organization = organizations.findById(view.organizationId());
            String name = organization.map(OrganizationView::name).orElse("OPT " + view.organizationId());
            return new BancoOfferedMeasureView(view.organizationId(), name,
                organization.map(OrganizationView::municipalityCode).orElse(null),
                organization.map(OrganizationView::municipality).orElse(null),
                view.measureId(), view.measureName(), view.slots());
        }).sorted(Comparator.comparing(BancoOfferedMeasureView::organizationName)
            .thenComparing(BancoOfferedMeasureView::measureName)).toList();
    }

    private UUID requireOptOrganizationId() {
        CurrentUser currentUser = identityQueryService.currentUser();
        if (currentUser == null || currentUser.role() != UserRole.OPERATORE_OPT || currentUser.organizationId() == null) {
            throw new AccessDeniedException("Operazione consentita solo agli operatori di una Organizzazione Partner Territoriale");
        }
        return currentUser.organizationId();
    }

    private List<WeeklySlot> toDomainSlots(List<WeeklySlotDto> dtos) {
        return dtos.stream()
            .map(dto -> new WeeklySlot(dto.dayOfWeek(), dto.startTime(), dto.endTime()))
            .toList();
    }

    private OfferedMeasureView toView(OfferedMeasure offered) {
        String measureName = catalogQueryService.findById(offered.getMeasureId())
            .map(MeasureView::name)
            .orElse("Misura " + offered.getMeasureId());

        List<WeeklySlotView> slotViews = offered.getAvailabilitySlots().stream()
            .map(slot -> new WeeklySlotView(slot.getDayOfWeek(), slot.getStartTime(), slot.getEndTime()))
            .toList();

        return new OfferedMeasureView(
            offered.getId(),
            offered.getOrganizationId(),
            offered.getMeasureId(),
            measureName,
            slotViews
        );
    }
}
