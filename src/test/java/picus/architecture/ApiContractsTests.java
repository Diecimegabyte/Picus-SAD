package picus.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Verifica i contratti API dei moduli ({@code docs/architecture/09-api-dei-moduli.md}):
 * ogni modulo espone la propria interfaccia, il package {@code api} contiene solo contratti
 * e nessun record API porta dati identificativi degli assistiti (QS-03).
 */
class ApiContractsTests {

    static final String ROOT = "picus";

    static Stream<Arguments> contracts() {
        return Stream.of(
                Arguments.of("identity", "IdentityQueryService", List.of("currentUser", "currentOperator", "findActiveOperators", "findOperatorContact")),
                Arguments.of("organizations", "OrganizationQueryService", List.of("findById", "exists", "existsOptByTaxCode", "findAllOpts")),
                Arguments.of("organizations", "OrganizationAdministrationService", List.of("registerOpt")),
                Arguments.of("catalog", "CatalogQueryService", List.of("activeMeasures", "findById")),
                Arguments.of("providers", "ProviderQueryService", List.of("findProvidersOffering", "findProvidersOffering", "findById", "findProviderIdsAnsweredBy", "findOfferedMeasuresByOrganization")),
                Arguments.of("requests", "RequestQueryService", List.of("findById", "findByRequestingOrganization")),
                Arguments.of("requests", "PendingWorkQueryService", List.of("forCurrentUser")),
                Arguments.of("requests", "RequestStatisticsQueryService", List.of("countByOrganization")),
                Arguments.of("communications", "RecipientGroupQueryService", List.of("findAllGroups", "findGroupById", "findGroupsByTargetType", "resolveRecipients")),
                Arguments.of("communications", "CommunicationInboxQueryService", List.of("countUnreadForCurrentUser")),
                Arguments.of("reporting", "SectionOneQueryService", List.of("aggregateForQuarter")),
                Arguments.of("reporting", "QuarterlySheetReminderQueryService", List.of("operatorsToRemind")));
    }

    @ParameterizedTest(name = "{0}.api.{1}")
    @MethodSource("contracts")
    void moduleExposesItsContract(String module, String type, List<String> methods) throws Exception {
        Class<?> contract = Class.forName(ROOT + "." + module + ".api." + type);
        assertThat(contract.isInterface()).isTrue();
        assertThat(Arrays.stream(contract.getDeclaredMethods()).map(Method::getName))
                .containsExactlyInAnyOrderElementsOf(methods);
    }

    @Test
    void apiPackagesContainOnlyContracts() {
        JavaClasses api = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(ROOT);
        classes().that().resideInAPackage(ROOT + ".(*).api..")
                .should().beInterfaces().orShould().beRecords().orShould().beEnums()
                .check(api);
    }

    @Test
    void apiTypesExchangeNoIdentifyingDataOfAssistedPeople() {
        // QS-03: nessun componente dei record API ha un nome che indica dati identificativi
        List<String> forbidden = List.of(
                "firstname", "lastname", "surname", "fiscalcode", "codicefiscale", "address", "birth");

        JavaClasses production = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(ROOT);

        List<String> checked = new ArrayList<>();
        List<String> violations = new ArrayList<>();
        for (JavaClass type : production) {
            if (!type.getPackageName().matches(ROOT.replace(".", "\\.") + "\\.\\w+\\.api(\\..*)?")) {
                continue;
            }
            if (!type.isRecord()) {
                continue;
            }
            checked.add(type.getName());
            for (RecordComponent component : type.reflect().getRecordComponents()) {
                String name = component.getName().toLowerCase();
                for (String word : forbidden) {
                    if (name.contains(word)) {
                        violations.add(type.getName() + "." + component.getName() + " contiene '" + word + "'");
                    }
                }
            }
        }

        assertThat(checked).as("record API controllati").isNotEmpty();
        assertThat(violations).as("componenti con dati identificativi").isEmpty();
    }
}
