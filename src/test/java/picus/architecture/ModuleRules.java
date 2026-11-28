package picus.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.List;
import java.util.Optional;

/**
 * Regole di dipendenza di {@code docs/architecture/03-module-view.md} (§3), parametriche
 * nel package radice. Il modulo di una classe è il primo segmento di package dopo la radice:
 * per {@code picus.requests.web.X} con radice {@code picus} è {@code requests}.
 */
public final class ModuleRules {

    private static final String DOC = "docs/architecture/03-module-view.md §3";
    private static final String SHARED_MODULE = "shared";

    private ModuleRules() {
    }

    /** Regola 1: i componenti web non usano repository né infrastructure. */
    static ArchRule webDoesNotUseRepositoriesOrInfrastructure(String root) {
        return noClasses().that().resideInAPackage(root + ".*.web..")
                .should().dependOnClassesThat().resideInAPackage(root + ".*.infrastructure..")
                .orShould().dependOnClassesThat().haveSimpleNameEndingWith("Repository")
                .allowEmptyShould(true)
                .because("regola 1 di " + DOC + ": i componenti web invocano gli application service, non i repository");
    }

    /** Regola 2: gli application service non dipendono da web né da infrastructure. */
    static ArchRule applicationDoesNotDependOnWebOrInfrastructure(String root) {
        return noClasses().that().resideInAPackage(root + ".*.application..")
                .should().dependOnClassesThat().resideInAnyPackage(root + ".*.web..", root + ".*.infrastructure..")
                .allowEmptyShould(true)
                .because("regola 2 di " + DOC + ": gli application service dipendono da astrazioni del dominio");
    }

    /** Regole 2 e 3: il dominio non dipende da altri livelli né da Spring MVC. */
    static ArchRule domainDoesNotDependOnOtherLayers(String root) {
        return noClasses().that().resideInAPackage(root + ".*.domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        root + ".*.web..", root + ".*.application..", root + ".*.infrastructure..",
                        root + ".*.api..", "org.springframework.web..")
                .allowEmptyShould(true)
                .because("regole 2 e 3 di " + DOC + ": il dominio non dipende dagli altri livelli (le annotazioni JPA sono ammesse, ADR-004)");
    }

    /** Regola 3: l'infrastructure non dipende da web né da application. */
    static ArchRule infrastructureDoesNotDependOnWebOrApplication(String root) {
        return noClasses().that().resideInAPackage(root + ".*.infrastructure..")
                .should().dependOnClassesThat().resideInAnyPackage(root + ".*.web..", root + ".*.application..")
                .allowEmptyShould(true)
                .because("regola 3 di " + DOC + ": l'infrastructure implementa i contratti del dominio, non dipende dai livelli superiori");
    }

    /** Regole 4 e 5: un modulo usa un altro modulo solo tramite il suo package {@code api} (o il kernel {@code shared.domain}). */
    static ArchRule modulesUseOtherModulesOnlyThroughApi(String root) {
        return classes().that().resideInAPackage(root + "..")
                .should(useOtherModulesOnlyThroughApi(root))
                .allowEmptyShould(true)
                .because("regole 4 e 5 di " + DOC + ": gli altri moduli si usano solo tramite api, mai tramite interni");
    }

    /** Regola 5: le api non espongono classi di domain, infrastructure, web o application. */
    static ArchRule apiDoesNotExposeInternals(String root) {
        return noClasses().that().resideInAPackage(root + ".*.api..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        root + ".*.domain..", root + ".*.infrastructure..", root + ".*.web..", root + ".*.application..")
                .allowEmptyShould(true)
                .because("regola 5 di " + DOC + ": l'api espone contratti, non le classi interne del modulo");
    }

    /** Regola 6 (proposta): nessun ciclo di dipendenze tra moduli. */
    static ArchRule modulesAreFreeOfCycles(String root) {
        return slices().matching(root + ".(*)..").should().beFreeOfCycles()
                .because("regola 6 di " + DOC + ": nessun ciclo di dipendenze tra moduli");
    }

    static List<ArchRule> all(String root) {
        return List.of(
                webDoesNotUseRepositoriesOrInfrastructure(root),
                applicationDoesNotDependOnWebOrInfrastructure(root),
                domainDoesNotDependOnOtherLayers(root),
                infrastructureDoesNotDependOnWebOrApplication(root),
                modulesUseOtherModulesOnlyThroughApi(root),
                apiDoesNotExposeInternals(root),
                modulesAreFreeOfCycles(root));
    }

    private static ArchCondition<JavaClass> useOtherModulesOnlyThroughApi(String root) {
        return new ArchCondition<>("use other modules only through their api") {
            @Override
            public void check(JavaClass origin, ConditionEvents events) {
                Optional<String> originModule = moduleOf(root, origin.getPackageName());
                if (originModule.isEmpty()) {
                    return;
                }
                String sharedDomainPackage = root + "." + SHARED_MODULE + ".domain";
                for (Dependency dependency : origin.getDirectDependenciesFromSelf()) {
                    JavaClass target = dependency.getTargetClass();
                    Optional<String> targetModule = moduleOf(root, target.getPackageName());
                    if (targetModule.isEmpty() || targetModule.get().equals(originModule.get())) {
                        continue;
                    }
                    String targetPackage = target.getPackageName();
                    if (SHARED_MODULE.equals(targetModule.get())
                            && (targetPackage.equals(sharedDomainPackage)
                            || targetPackage.startsWith(sharedDomainPackage + "."))) {
                        continue;
                    }
                    String apiPackage = root + "." + targetModule.get() + ".api";
                    if (!targetPackage.equals(apiPackage) && !targetPackage.startsWith(apiPackage + ".")) {
                        events.add(SimpleConditionEvent.violated(dependency, String.format(
                                "%s dipende da %s, nel modulo '%s', fuori dal package api %s",
                                origin.getName(), target.getName(), targetModule.get(), apiPackage)));
                    }
                }
            }
        };
    }

    private static Optional<String> moduleOf(String root, String packageName) {
        String prefix = root + ".";
        if (!packageName.startsWith(prefix)) {
            return Optional.empty();
        }
        String rest = packageName.substring(prefix.length());
        int dot = rest.indexOf('.');
        return Optional.of(dot < 0 ? rest : rest.substring(0, dot));
    }
}
