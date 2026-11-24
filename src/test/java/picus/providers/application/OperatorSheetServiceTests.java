package picus.providers.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.OperatorContactView;
import picus.identity.api.UserRole;
import picus.organizations.api.Municipality;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationType;
import picus.organizations.api.OrganizationView;
import picus.providers.domain.OperatorSheet;
import picus.providers.domain.OperatorSheetCategory;
import picus.providers.domain.OperatorSheetRepository;
import picus.providers.domain.Provider;
import picus.providers.domain.ProviderKind;
import picus.providers.domain.ProviderRepository;

@ExtendWith(MockitoExtension.class)
class OperatorSheetServiceTests {

    private static final UUID ORG = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MEASURE = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID ACCOUNT = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final String MAIN = "063049";
    private static final String OTHER = "063075";

    @Mock
    private OperatorSheetRepository sheets;

    @Mock
    private ProviderRepository providers;

    @Mock
    private IdentityQueryService identity;

    @Mock
    private OrganizationQueryService organizations;

    @Mock
    private MunicipalityDirectory directory;

    @Mock
    private CatalogQueryService catalog;

    private OperatorSheetService service;

    @BeforeEach
    void setUp() {
        service = new OperatorSheetService(sheets, providers, identity, organizations, directory, catalog);
    }

    @Test
    void nonBancoUserCannotReadOrCreateSheets() {
        authenticate(UserRole.OPERATORE_OPT);

        assertThatThrownBy(() -> service.listSheets()).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.createOptOperatorSheet(optCommand(ORG, Set.of(MEASURE))))
            .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(sheets, providers);
    }

    @Test
    void createBancoSheetReusesTheExistingProviderOfTheAccount() {
        authenticate(UserRole.OPERATORE_BANCO);
        when(identity.findOperatorContact(ACCOUNT)).thenReturn(Optional.of(contact(true)));
        when(directory.find(MAIN)).thenReturn(Optional.of(municipality(MAIN, "Napoli")));
        when(directory.find(OTHER)).thenReturn(Optional.of(municipality(OTHER, "Pozzuoli")));
        when(catalog.activeMeasures()).thenReturn(List.of(new MeasureView(MEASURE, "Ascolto", "Descrizione")));
        Provider existing = new Provider(UUID.randomUUID(), "Vecchio nome", ProviderKind.OPERATORE_PAGATO_DAL_BANCO,
            "Altro comune", Set.of(), null, ACCOUNT);
        when(providers.findByAccountUserId(ACCOUNT)).thenReturn(List.of(existing));

        UUID sheetId = service.createBancoOperatorSheet(new CreateBancoOperatorSheetCommand(ACCOUNT,
            "Psicologo", true, false, MAIN, Set.of(MAIN, OTHER), Set.of(MEASURE)));

        assertThat(existing.getDisplayName()).isEqualTo("Mario Bianchi");
        assertThat(existing.getMunicipality()).isEqualTo("Napoli");
        assertThat(existing.getCoveredMunicipalityCodes()).containsExactly(OTHER);
        assertThat(existing.getOfferedMeasureIds()).containsExactly(MEASURE);

        ArgumentCaptor<OperatorSheet> captor = ArgumentCaptor.forClass(OperatorSheet.class);
        verify(sheets).save(captor.capture());
        OperatorSheet saved = captor.getValue();
        assertThat(saved.getId()).isEqualTo(sheetId);
        assertThat(saved.getCategory()).isEqualTo(OperatorSheetCategory.OPERATORE_DEL_BANCO);
        assertThat(saved.getProviderId()).isEqualTo(existing.getId());
        assertThat(saved.getAccountUserId()).isEqualTo(ACCOUNT);
    }

    @Test
    void createBancoSheetRejectsUnknownOrInactiveAccount() {
        authenticate(UserRole.OPERATORE_BANCO);
        CreateBancoOperatorSheetCommand unknown = new CreateBancoOperatorSheetCommand(ACCOUNT, "Psicologo",
            true, false, MAIN, Set.of(), Set.of(MEASURE));

        assertThatThrownBy(() -> service.createBancoOperatorSheet(unknown))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Scegli un operatore del Banco attivo.");

        when(identity.findOperatorContact(ACCOUNT)).thenReturn(Optional.of(contact(false)));
        assertThatThrownBy(() -> service.createBancoOperatorSheet(unknown))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Scegli un operatore del Banco attivo.");
        verify(sheets, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void createBancoSheetRejectsASecondSheetForTheSameAccount() {
        authenticate(UserRole.OPERATORE_BANCO);
        when(identity.findOperatorContact(ACCOUNT)).thenReturn(Optional.of(contact(true)));
        when(sheets.findByAccountUserId(ACCOUNT)).thenReturn(Optional.of(
            OperatorSheet.forBancoOperator(UUID.randomUUID(), ACCOUNT, "Psicologo", true, false)));

        assertThatThrownBy(() -> service.createBancoOperatorSheet(new CreateBancoOperatorSheetCommand(ACCOUNT,
            "Psicologo", true, false, MAIN, Set.of(), Set.of(MEASURE))))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Questo operatore ha già una scheda.");
        verify(providers, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void createOptSheetCreatesAnOptProviderAndAnInPersonSheet() {
        authenticate(UserRole.OPERATORE_BANCO);
        stubOptOrganization();
        stubCoverage(MAIN, OTHER);

        UUID sheetId = service.createOptOperatorSheet(new CreateOptOperatorSheetCommand(ORG, "  Anna Verdi ",
            "0811234567", "anna@opt.it", "Educatrice", MAIN, Set.of(OTHER), Set.of(MEASURE)));

        ArgumentCaptor<Provider> providerCaptor = ArgumentCaptor.forClass(Provider.class);
        verify(providers).save(providerCaptor.capture());
        Provider provider = providerCaptor.getValue();
        assertThat(provider.getKind()).isEqualTo(ProviderKind.OPERATORE_OPT);
        assertThat(provider.getOrganizationId()).isEqualTo(ORG);
        assertThat(provider.getAccountUserId()).isNull();
        assertThat(provider.getDisplayName()).isEqualTo("Anna Verdi");
        assertThat(provider.getCoveredMunicipalityCodes()).containsExactly(OTHER);

        ArgumentCaptor<OperatorSheet> sheetCaptor = ArgumentCaptor.forClass(OperatorSheet.class);
        verify(sheets).save(sheetCaptor.capture());
        OperatorSheet sheet = sheetCaptor.getValue();
        assertThat(sheet.getId()).isEqualTo(sheetId);
        assertThat(sheet.getCategory()).isEqualTo(OperatorSheetCategory.OPERATORE_OPT);
        assertThat(sheet.getProviderId()).isEqualTo(provider.getId());
        assertThat(sheet.isInPerson()).isTrue();
        assertThat(sheet.isRemote()).isFalse();
    }

    @Test
    void createOptSheetRejectsOrganizationThatIsNotAnOpt() {
        authenticate(UserRole.OPERATORE_BANCO);
        when(organizations.findAllOpts()).thenReturn(List.of());

        assertThatThrownBy(() -> service.createOptOperatorSheet(optCommand(ORG, Set.of(MEASURE))))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Scegli l'OPT di appartenenza.");
        verifyNoInteractions(providers, sheets);
    }

    @Test
    void coverageRejectsUnknownMainMunicipality() {
        authenticate(UserRole.OPERATORE_BANCO);
        stubOptOrganization();

        assertThatThrownBy(() -> service.createOptOperatorSheet(optCommand(ORG, Set.of(MEASURE))))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Scegli il comune principale.");
        verifyNoInteractions(providers, sheets);
    }

    @Test
    void coverageRejectsUnknownCoveredMunicipality() {
        authenticate(UserRole.OPERATORE_BANCO);
        stubOptOrganization();
        when(directory.find(MAIN)).thenReturn(Optional.of(municipality(MAIN, "Napoli")));

        assertThatThrownBy(() -> service.createOptOperatorSheet(new CreateOptOperatorSheetCommand(ORG, "Anna",
            "0811234567", "anna@opt.it", "Educatrice", MAIN, Set.of("999999"), Set.of(MEASURE))))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Comune non riconosciuto: 999999");
        verifyNoInteractions(providers, sheets);
    }

    @Test
    void coverageRejectsEmptyMeasures() {
        authenticate(UserRole.OPERATORE_BANCO);
        stubOptOrganization();
        when(directory.find(MAIN)).thenReturn(Optional.of(municipality(MAIN, "Napoli")));

        assertThatThrownBy(() -> service.createOptOperatorSheet(optCommand(ORG, Set.of())))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Scegli almeno una misura del catalogo.");
        verifyNoInteractions(providers, sheets);
    }

    @Test
    void coverageRejectsInactiveMeasure() {
        authenticate(UserRole.OPERATORE_BANCO);
        stubOptOrganization();
        when(directory.find(MAIN)).thenReturn(Optional.of(municipality(MAIN, "Napoli")));
        when(catalog.activeMeasures()).thenReturn(List.of());

        assertThatThrownBy(() -> service.createOptOperatorSheet(optCommand(ORG, Set.of(MEASURE))))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Misura non attiva a catalogo.");
        verifyNoInteractions(providers, sheets);
    }

    @Test
    void updatingACentroSheetDoesNotTouchTheCentroProvider() {
        authenticate(UserRole.OPERATORE_BANCO);
        UUID centroProvider = UUID.randomUUID();
        OperatorSheet sheet = OperatorSheet.forCentroStaff(centroProvider, "Psic. Rossi", "0811111111",
            "rossi@picus.it", "Psicologo", true, false);
        when(sheets.findById(sheet.getId())).thenReturn(Optional.of(sheet));

        service.updateSheet(sheet.getId(), new UpdateOperatorSheetCommand("Psicologo clinico", true, true,
            "Psic. Rossi", "0811111111", "rossi@picus.it", null, null, null));

        assertThat(sheet.getQualification()).isEqualTo("Psicologo clinico");
        assertThat(sheet.isRemote()).isTrue();
        verifyNoInteractions(providers, directory, catalog);
        verify(sheets).save(sheet);
    }

    @Test
    void updatingAnOptSheetForcesInPersonEvenIfRemoteIsRequested() {
        authenticate(UserRole.OPERATORE_BANCO);
        UUID providerId = UUID.randomUUID();
        OperatorSheet sheet = OperatorSheet.forOptOperator(providerId, "Anna Verdi", "0811234567",
            "anna@opt.it", "Educatrice");
        Provider provider = new Provider(providerId, "Anna Verdi", ProviderKind.OPERATORE_OPT, "Napoli",
            Set.of(), ORG, null);
        when(sheets.findById(sheet.getId())).thenReturn(Optional.of(sheet));
        when(providers.findById(providerId)).thenReturn(Optional.of(provider));
        when(directory.find(MAIN)).thenReturn(Optional.of(municipality(MAIN, "Napoli")));
        when(catalog.activeMeasures()).thenReturn(List.of(new MeasureView(MEASURE, "Ascolto", "Descrizione")));

        service.updateSheet(sheet.getId(), new UpdateOperatorSheetCommand("Educatrice", false, true,
            "Anna Verdi", "0811234567", "anna@opt.it", MAIN, Set.of(), Set.of(MEASURE)));

        assertThat(sheet.isInPerson()).isTrue();
        assertThat(sheet.isRemote()).isFalse();
        assertThat(provider.getOfferedMeasureIds()).containsExactly(MEASURE);
        verify(providers).save(provider);
    }

    @Test
    void updatingAnUnknownSheetFails() {
        authenticate(UserRole.OPERATORE_BANCO);
        UUID unknown = UUID.randomUUID();

        assertThatThrownBy(() -> service.updateSheet(unknown, new UpdateOperatorSheetCommand("Psicologo",
            true, false, null, null, null, null, null, null)))
            .isInstanceOf(OperatorSheetNotFoundException.class);
    }

    @Test
    void listSheetsBuildsTheTypologyLabelsAndReadsBancoContacts() {
        authenticate(UserRole.OPERATORE_BANCO);
        UUID bancoProvider = UUID.randomUUID();
        UUID optProvider = UUID.randomUUID();
        UUID centroProvider = UUID.randomUUID();
        UUID bancoAccountOutside = UUID.randomUUID();

        OperatorSheet banco = OperatorSheet.forBancoOperator(bancoProvider, ACCOUNT, "Psicologo", true, false);
        OperatorSheet outside = OperatorSheet.forBancoOperator(UUID.randomUUID(), bancoAccountOutside,
            "Educatore", false, true);
        OperatorSheet opt = OperatorSheet.forOptOperator(optProvider, "Anna Verdi", "0811234567",
            "anna@opt.it", "Educatrice");
        OperatorSheet centro = OperatorSheet.forCentroStaff(centroProvider, "Psic. Rossi", "0811111111",
            "rossi@picus.it", "Psicologo", true, false);
        when(sheets.findAll()).thenReturn(List.of(centro, opt, outside, banco));

        when(identity.findOperatorContact(ACCOUNT)).thenReturn(Optional.of(contact(true)));
        when(identity.findOperatorContact(bancoAccountOutside)).thenReturn(Optional.of(new OperatorContactView(
            bancoAccountOutside, "Luca Neri", "Esterno sul territorio", "luca@banco.it", "0812222222", true)));

        Provider bancoP = new Provider(bancoProvider, "Mario Bianchi", ProviderKind.OPERATORE_PAGATO_DAL_BANCO,
            "Napoli", Set.of(), null, ACCOUNT);
        Provider outsideP = new Provider(outside.getProviderId(), "Luca Neri",
            ProviderKind.OPERATORE_PAGATO_DAL_BANCO, "Napoli", Set.of(), null, bancoAccountOutside);
        Provider optP = new Provider(optProvider, "Anna Verdi", ProviderKind.OPERATORE_OPT, "Napoli",
            Set.of(MEASURE), ORG, null);
        Provider centroP = new Provider(centroProvider, "Centro PICUS", ProviderKind.CENTRO_PICUS, "Napoli",
            Set.of(MEASURE));
        centroP.updateCoverage("Centro PICUS", "Napoli", Set.of(OTHER), Set.of(MEASURE));
        when(providers.findById(bancoProvider)).thenReturn(Optional.of(bancoP));
        when(providers.findById(outside.getProviderId())).thenReturn(Optional.of(outsideP));
        when(providers.findById(optProvider)).thenReturn(Optional.of(optP));
        when(providers.findById(centroProvider)).thenReturn(Optional.of(centroP));
        when(organizations.findById(ORG)).thenReturn(Optional.of(
            new OrganizationView(ORG, "OPT Alpha", "Napoli", OrganizationType.OPT, MAIN)));
        when(catalog.findById(MEASURE)).thenReturn(Optional.of(new MeasureView(MEASURE, "Ascolto", "Descrizione")));
        when(directory.find(OTHER)).thenReturn(Optional.of(municipality(OTHER, "Pozzuoli")));

        List<OperatorSheetView> views = service.listSheets();

        assertThat(views).extracting(OperatorSheetView::typologyLabel).containsExactly(
            "Esterno messo a disposizione da un'OPT",
            "Esterno sul territorio pagato dal Banco",
            "Interno pagato dal Banco",
            "Interno pagato dal Banco · Centro PICUS");
        OperatorSheetView optView = views.get(0);
        assertThat(optView.organizationName()).isEqualTo("OPT Alpha");
        assertThat(optView.fullName()).isEqualTo("Anna Verdi");
        assertThat(optView.contactsEditable()).isTrue();
        assertThat(optView.modeEditable()).isFalse();
        OperatorSheetView bancoView = views.get(2);
        assertThat(bancoView.fullName()).isEqualTo("Mario Bianchi");
        assertThat(bancoView.email()).isEqualTo("mario@banco.it");
        assertThat(bancoView.contactsEditable()).isFalse();
        OperatorSheetView centroView = views.get(3);
        assertThat(centroView.coveredMunicipalities()).containsExactly("Pozzuoli");
        assertThat(centroView.coverageEditable()).isFalse();
        assertThat(centroView.organizationName()).isNull();
    }

    @Test
    void findForEditGivesTheMainCodeCoveredCodesAndMeasuresOfTheCentroSheet() {
        authenticate(UserRole.OPERATORE_BANCO);
        UUID sheetId = UUID.randomUUID();
        UUID providerId = UUID.randomUUID();
        OperatorSheet centro = OperatorSheet.forCentroStaff(sheetId, providerId, "Psicologo demo", "0811234567",
            "psicologo@centro.it", "Psicologo", false, true);
        when(sheets.findById(sheetId)).thenReturn(Optional.of(centro));
        when(providers.findById(providerId)).thenReturn(Optional.of(
            new Provider(providerId, "Centro PICUS", ProviderKind.CENTRO_PICUS, "Salerno", Set.of(MEASURE))));
        when(directory.findByName("Salerno")).thenReturn(Optional.of(municipality("065146", "Salerno")));
        when(catalog.findById(MEASURE)).thenReturn(Optional.of(new MeasureView(MEASURE, "Ascolto", "Descrizione")));

        var data = service.findForEdit(sheetId).orElseThrow();

        assertThat(data.municipalityCode()).isEqualTo("065146");
        assertThat(data.coveredMunicipalityCodes()).isEmpty();
        assertThat(data.measureIds()).containsExactly(MEASURE);
        assertThat(data.view().coverageEditable()).isFalse();
        assertThat(data.view().typologyLabel()).isEqualTo("Interno pagato dal Banco · Centro PICUS");
    }

    private void authenticate(UserRole role) {
        when(identity.currentUser()).thenReturn(new CurrentUser(UUID.randomUUID(), "utente", role,
            role == UserRole.OPERATORE_OPT ? ORG : null));
    }

    private void stubOptOrganization() {
        when(organizations.findAllOpts()).thenReturn(List.of(
            new OrganizationView(ORG, "OPT Alpha", "Napoli", OrganizationType.OPT, MAIN)));
    }

    private void stubCoverage(String main, String covered) {
        when(directory.find(main)).thenReturn(Optional.of(municipality(main, "Napoli")));
        when(directory.find(covered)).thenReturn(Optional.of(municipality(covered, "Pozzuoli")));
        when(catalog.activeMeasures()).thenReturn(List.of(new MeasureView(MEASURE, "Ascolto", "Descrizione")));
    }

    private static CreateOptOperatorSheetCommand optCommand(UUID org, Set<UUID> measures) {
        return new CreateOptOperatorSheetCommand(org, "Anna Verdi", "0811234567", "anna@opt.it", "Educatrice",
            MAIN, Set.of(), measures);
    }

    private static OperatorContactView contact(boolean active) {
        return new OperatorContactView(ACCOUNT, "Mario Bianchi", "Interno", "mario@banco.it", "0813333333", active);
    }

    private static Municipality municipality(String code, String name) {
        return new Municipality(code, name, "063", "NA");
    }
}
