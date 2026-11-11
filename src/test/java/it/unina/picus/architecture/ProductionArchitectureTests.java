package it.unina.picus.architecture;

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

    static final String ROOT = "it.unina.picus";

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
    void modulesDoNotDependOnShell() {
        noClasses().that().resideInAnyPackage(
                ROOT + ".identity..", ROOT + ".organizations..", ROOT + ".catalog..",
                ROOT + ".requests..", ROOT + ".providers..")
            .should().dependOnClassesThat().resideInAPackage(ROOT + ".shell..")
            .allowEmptyShould(true)
            .check(production());
    }
}
