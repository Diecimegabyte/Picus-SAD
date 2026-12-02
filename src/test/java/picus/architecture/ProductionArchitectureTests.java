package picus.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

/**
 * Esegue le regole di architettura sul codice di produzione. Le fixture di prova
 * (sotto {@code archfixture}) non devono mai entrare in questo controllo.
 */
class ProductionArchitectureTests {

    static final String ROOT = "picus";

    private JavaClasses production() {
        return new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(ROOT);
    }

    @Test
    void productionCodeSatisfiesEveryRule() {
        JavaClasses classes = production();
        ModuleRules.all(ROOT).forEach(rule -> rule.check(classes));
    }

    @Test
    void fixturesAreNotPartOfProductionCheck() {
        assertThat(production().stream().map(JavaClass::getPackageName))
                .noneMatch(p -> p.startsWith(ROOT + ".archfixture"));
    }

    @Test
    void sharedDomainDoesNotDependOnAnyModule() {
        noClasses().that().resideInAPackage(ROOT + ".shared..")
                .should().dependOnClassesThat(
                        JavaClass.Predicates.resideInAPackage(ROOT + ".(*)..")
                                .and(JavaClass.Predicates.resideOutsideOfPackage(ROOT + ".shared..")))
                .allowEmptyShould(true)
                .check(production());
    }

    @Test
    void modulesDoNotDependOnShell() {
        noClasses().that().resideInAnyPackage(
                        ROOT + ".identity..", ROOT + ".organizations..", ROOT + ".catalog..",
                        ROOT + ".requests..", ROOT + ".providers..", ROOT + ".communications..",
                        ROOT + ".reporting..")
                .should().dependOnClassesThat().resideInAPackage(ROOT + ".shell..")
                .allowEmptyShould(true)
                .check(production());
    }

    /**
     * Elenco chiuso dei contratti letti dal guscio (AB-16, #211). Nessun modulo dipende da shell, quindi un arco da shell
     * non crea cicli e le altre regole non lo vedono: senza questo elenco era entrato quello verso reporting.
     */
    @Test
    void shellDependsOnlyOnAllowedModuleApis() {
        classes().that().resideInAPackage(ROOT + ".shell..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(
                        ROOT + ".shell..",
                        ROOT + ".requests.api..",
                        ROOT + ".communications.api..",
                        "java..",
                        "jakarta..",
                        "org.springframework..",
                        "org.slf4j..",
                        "lombok..")
                .allowEmptyShould(true)
                .check(production());
    }

    @Test
    void communicationsDependsOnlyOnAllowedModuleApis() {
        classes().that().resideInAPackage(ROOT + ".communications..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(
                        ROOT + ".communications..",
                        ROOT + ".organizations.api..",
                        ROOT + ".identity.api..",
                        // ADR-012: rilevatore del codice fiscale comune (come requests e reporting) e lista chiusa di tag.
                        ROOT + ".shared.domain..",
                        "org.owasp.html..",
                        "java..",
                        "jakarta..",
                        "org.springframework..",
                        "org.slf4j..",
                        "lombok..")
                .allowEmptyShould(true)
                .check(production());
    }

    @Test
    void noDomainModuleDependsOnCommunications() {
        noClasses().that().resideInAnyPackage(
                        ROOT + ".identity..", ROOT + ".organizations..", ROOT + ".catalog..",
                        ROOT + ".requests..", ROOT + ".providers..", ROOT + ".reporting..")
                .should().dependOnClassesThat().resideInAPackage(ROOT + ".communications..")
                .allowEmptyShould(true)
                .check(production());
    }

    @Test
    void reportingDependsOnlyOnAllowedModuleApis() {
        classes().that().resideInAPackage(ROOT + ".reporting..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(
                        ROOT + ".reporting..",
                        ROOT + ".shared.domain..",
                        ROOT + ".identity.api..",
                        ROOT + ".organizations.api..",
                        ROOT + ".catalog.api..",
                        ROOT + ".requests.api..",
                        "java..",
                        "jakarta..",
                        "org.springframework..",
                        "org.slf4j..",
                        "lombok..")
                .allowEmptyShould(true)
                .check(production());
    }

    @Test
    void reportingDoesNotReachRequestsInternals() {
        noClasses().that().resideInAPackage(ROOT + ".reporting..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        ROOT + ".requests.domain..", ROOT + ".requests.application..",
                        ROOT + ".requests.infrastructure..", ROOT + ".requests.web..")
                .allowEmptyShould(true)
                .check(production());
    }

    @Test
    void noDomainModuleDependsOnReporting() {
        noClasses().that().resideInAnyPackage(
                        ROOT + ".identity..", ROOT + ".organizations..", ROOT + ".catalog..",
                        ROOT + ".requests..", ROOT + ".providers..", ROOT + ".communications..")
                .should().dependOnClassesThat().resideInAPackage(ROOT + ".reporting..")
                .allowEmptyShould(true)
                .check(production());
    }
}
