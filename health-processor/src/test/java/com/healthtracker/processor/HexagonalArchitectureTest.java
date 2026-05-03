package com.healthtracker.processor;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Enforces hexagonal architecture dependency rules for the health-processor service.
 * The dependency direction must always be: infrastructure → application → domain.
 */
@AnalyzeClasses(
        packages = "com.healthtracker.processor",
        importOptions = ImportOption.DoNotIncludeTests.class
)
public class HexagonalArchitectureTest {

    /**
     * Domain layer must not depend on infrastructure layer (adapters, JPA, Kafka, REST).
     */
    @ArchTest
    static final ArchRule domainShouldNotDependOnInfrastructure =
            noClasses()
                    .that().resideInAPackage("com.healthtracker.processor.domain..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("com.healthtracker.processor.infrastructure..")
                    .because("Domain must not depend on infrastructure layer");

    /**
     * Domain layer must not depend on the application layer.
     */
    @ArchTest
    static final ArchRule domainShouldNotDependOnApplication =
            noClasses()
                    .that().resideInAPackage("com.healthtracker.processor.domain..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("com.healthtracker.processor.application..")
                    .because("Domain must not depend on application layer");

    /**
     * Application layer must not depend on infrastructure layer.
     */
    @ArchTest
    static final ArchRule applicationShouldNotDependOnInfrastructure =
            noClasses()
                    .that().resideInAPackage("com.healthtracker.processor.application..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("com.healthtracker.processor.infrastructure..")
                    .because("Application layer must not depend on infrastructure layer");

    /**
     * Domain model classes must not use Spring annotations.
     */
    @ArchTest
    static final ArchRule domainModelShouldNotUseSpringAnnotations =
            noClasses()
                    .that().resideInAPackage("com.healthtracker.processor.domain.model..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("org.springframework..")
                    .because("Domain model must be pure Java with no Spring dependencies");

    /**
     * Domain model classes must not use JPA annotations.
     */
    @ArchTest
    static final ArchRule domainModelShouldNotUseJpaAnnotations =
            noClasses()
                    .that().resideInAPackage("com.healthtracker.processor.domain.model..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("jakarta.persistence..")
                    .because("Domain model must be pure Java with no JPA dependencies");
}
