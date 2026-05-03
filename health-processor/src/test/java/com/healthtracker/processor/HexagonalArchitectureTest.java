package com.healthtracker.processor;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(
        packages = "com.healthtracker.processor",
        importOptions = ImportOption.DoNotIncludeTests.class
)
public class HexagonalArchitectureTest {

    @ArchTest
    static final ArchRule domainShouldNotDependOnInfrastructure =
            noClasses()
                    .that().resideInAPackage("com.healthtracker.processor.domain..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("com.healthtracker.processor.infrastructure..")
                    .because("Domain must not depend on infrastructure layer");

    @ArchTest
    static final ArchRule domainShouldNotDependOnApplication =
            noClasses()
                    .that().resideInAPackage("com.healthtracker.processor.domain..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("com.healthtracker.processor.application..")
                    .because("Domain must not depend on application layer");

    @ArchTest
    static final ArchRule applicationShouldNotDependOnInfrastructure =
            noClasses()
                    .that().resideInAPackage("com.healthtracker.processor.application..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("com.healthtracker.processor.infrastructure..")
                    .because("Application layer must not depend on infrastructure layer");

    @ArchTest
    static final ArchRule domainModelShouldNotUseSpringAnnotations =
            noClasses()
                    .that().resideInAPackage("com.healthtracker.processor.domain.model..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("org.springframework..")
                    .because("Domain model must be pure Java with no Spring dependencies");

    @ArchTest
    static final ArchRule domainModelShouldNotUseJpaAnnotations =
            noClasses()
                    .that().resideInAPackage("com.healthtracker.processor.domain.model..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("jakarta.persistence..")
                    .because("Domain model must be pure Java with no JPA dependencies");

    @ArchTest
    static final ArchRule domainServicesShouldNotCallInstantNow =
            noClasses()
                    .that().resideInAPackage("com.healthtracker.processor.domain.service..")
                    .should().callMethod(java.time.Instant.class, "now")
                    .because("Domain services must use injected Clock, not Instant.now()");

    @ArchTest
    static final ArchRule domainServicesShouldNotCallUuidRandomUUID =
            noClasses()
                    .that().resideInAPackage("com.healthtracker.processor.domain.service..")
                    .should().callMethod(java.util.UUID.class, "randomUUID")
                    .because("Domain services must use injected IdGenerator, not UUID.randomUUID()");
}
