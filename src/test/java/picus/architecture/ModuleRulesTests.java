package picus.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Prova le regole di {@link ModuleRules} su fixture che le rispettano e su fixture che le violano.
 */
class ModuleRulesTests {

    static final String GOOD = "picus.archfixture.good";
    static final String BAD = "picus.archfixture.bad";

    @Test
    void correctModulesSatisfyEveryRule() {
        JavaClasses classes = new ClassFileImporter().importPackages(GOOD);
        assertThat(classes).isNotEmpty();
        ModuleRules.all(GOOD).forEach(rule -> rule.check(classes));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("violations")
    void eachRuleRejectsItsViolation(String ruleName, ArchRule rule, String offendingClass) {
        JavaClasses classes = new ClassFileImporter().importPackages(BAD);
        assertThatThrownBy(() -> rule.check(classes))
            .isInstanceOf(AssertionError.class)
            .hasMessageContaining(offendingClass);
    }

    static Stream<Arguments> violations() {
        return Stream.of(
            Arguments.of("webDoesNotUseRepositoriesOrInfrastructure",
                ModuleRules.webDoesNotUseRepositoriesOrInfrastructure(BAD), "RepositoryUsingController"),
            Arguments.of("applicationDoesNotDependOnWebOrInfrastructure",
                ModuleRules.applicationDoesNotDependOnWebOrInfrastructure(BAD), "WebAwareService"),
            Arguments.of("domainDoesNotDependOnOtherLayers",
                ModuleRules.domainDoesNotDependOnOtherLayers(BAD), "ServiceAwareOrder"),
            Arguments.of("infrastructureDoesNotDependOnWebOrApplication",
                ModuleRules.infrastructureDoesNotDependOnWebOrApplication(BAD), "ServiceAwareAdapter"),
            Arguments.of("modulesUseOtherModulesOnlyThroughApi",
                ModuleRules.modulesUseOtherModulesOnlyThroughApi(BAD), "OrderEntityReader"),
            Arguments.of("apiDoesNotExposeInternals",
                ModuleRules.apiDoesNotExposeInternals(BAD), "LeakingApi"),
            Arguments.of("modulesAreFreeOfCycles",
                ModuleRules.modulesAreFreeOfCycles(BAD), "StockAwareService")
        );
    }

    @Test
    void allReturnsTheSevenRules() {
        assertThat(ModuleRules.all(GOOD)).hasSize(7);
    }
}
