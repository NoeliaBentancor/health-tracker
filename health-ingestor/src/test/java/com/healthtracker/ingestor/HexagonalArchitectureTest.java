package com.healthtracker.ingestor;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(
        packages = "com.healthtracker.ingestor",
        importOptions = ImportOption.DoNotIncludeTests.class
)
public class HexagonalArchitectureTest {

    @ArchTest
    static final ArchRule domainShouldNotDependOnInfrastructure =
            noClasses()
                    .that().resideInAPackage("com.healthtracker.ingestor.domain..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("com.healthtracker.ingestor.infrastructure..")
                    .because("Domain layer must not depend on infrastructure");

    @ArchTest
    static final ArchRule domainShouldNotDependOnApplication =
            noClasses()
                    .that().resideInAPackage("com.healthtracker.ingestor.domain..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("com.healthtracker.ingestor.application..")
                    .because("Domain layer must not depend on application layer");

    @ArchTest
    static final ArchRule applicationShouldNotDependOnInfrastructure =
            noClasses()
                    .that().resideInAPackage("com.healthtracker.ingestor.application..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("com.healthtracker.ingestor.infrastructure..")
                    .because("Application layer must not depend on infrastructure layer");

    @ArchTest
    static final ArchRule domainModelShouldNotUseSpringAnnotations =
            noClasses()
                    .that().resideInAPackage("com.healthtracker.ingestor.domain.model..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("org.springframework..")
                    .because("Domain model must be pure Java with no Spring dependencies");
}
