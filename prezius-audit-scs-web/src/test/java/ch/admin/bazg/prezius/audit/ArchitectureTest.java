package ch.admin.bazg.prezius.audit;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.Architectures;
import jakarta.persistence.Entity;
import jakarta.validation.Constraint;
import org.apache.avro.specific.AvroGenerated;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Controller;
import org.springframework.stereotype.Repository;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "ch.admin.bazg.prezius.audit..", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String DOMAIN = "..audit.domain..";
    private static final String APPLICATION = "..audit.application..";
    private static final String ADAPTER = "..audit.adapter..";

    private static final Architectures.LayeredArchitecture HEXAGONAL_ARCHITECTURE =
            Architectures.layeredArchitecture()
                    .consideringOnlyDependenciesInLayers()
                    .layer("DOMAIN").definedBy(DOMAIN)
                    .layer("APPLICATION").definedBy(APPLICATION)
                    .layer("ADAPTER").definedBy(ADAPTER)
                    .whereLayer("ADAPTER").mayNotBeAccessedByAnyLayer()
                    .whereLayer("APPLICATION").mayOnlyBeAccessedByLayers("ADAPTER")
                    .whereLayer("DOMAIN").mayOnlyBeAccessedByLayers("APPLICATION", "ADAPTER");

    @ArchTest
    static final ArchRule layers_mayOnlyUseAllowedDependencies = HEXAGONAL_ARCHITECTURE;

    @ArchTest
    static final ArchRule persistencePorts_areInterfacesAndEndWithPort = classes()
            .that().resideInAnyPackage("..audit.application.ports.out..")
            .and().areTopLevelClasses()
            .should().beInterfaces()
            .andShould().haveSimpleNameEndingWith("Port");

    @ArchTest
    static final ArchRule inputPorts_areInterfacesAndEndWithUseCaseOrQuery = classes()
            .that().resideInAnyPackage("..audit.application.ports.in..")
            .and().areInterfaces()
            .and().areNotAnnotatedWith(Constraint.class)
            .should().haveSimpleNameEndingWith("UseCase")
            .orShould().haveSimpleNameEndingWith("Query");

    @ArchTest
    static final ArchRule inputPorts_areInterfaces = classes()
            .that().resideInAnyPackage("..audit.application.ports.in..")
            .and().areTopLevelClasses()
            .should().beInterfaces();

    @ArchTest
    static final ArchRule outputPorts_areInterfacesAndEndWithPort = classes()
            .that().resideInAnyPackage("..audit.application.ports.out..")
            .and().areInterfaces()
            .should().haveSimpleNameEndingWith("Port");

    @ArchTest
    static final ArchRule outputPorts_areInterfaces = classes()
            .that().resideInAnyPackage("..audit.application.ports.out..")
            .and().areTopLevelClasses()
            .should().beInterfaces();

    @ArchTest
    static final ArchRule applicationLayer_doesNotDependOnTransportTypes = noClasses()
            .that().resideInAnyPackage(APPLICATION)
            .should().dependOnClassesThat().areAnnotatedWith(AvroGenerated.class)
            .orShould().dependOnClassesThat().haveSimpleNameEndingWith("Dto")
            .orShould().dependOnClassesThat().resideInAnyPackage("..audit.api.ui..");

    @ArchTest
    static final ArchRule applicationImplementations_arePackagePrivate = classes()
            .that().resideInAnyPackage("..audit.application.implementation..", "..audit.application.services..")
            .should().bePackagePrivate();

    @ArchTest
    static final ArchRule repositories_areOutsideTheDomain = classes()
            .that().areAssignableTo(JpaRepository.class)
            .should().resideInAnyPackage("..audit.adapter.out..");

    @ArchTest
    static final ArchRule entities_doNotExposePublicSetters = methods()
            .that().areDeclaredInClassesThat().areAnnotatedWith(Entity.class)
            .and().haveNameStartingWith("set")
            .should().notBePublic()
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule restControllers_areInTheInboundRestAdapter = classes()
            .that().areAnnotatedWith(Controller.class)
            .or().areAnnotatedWith(RestController.class)
            .and().resideOutsideOfPackage("..audit.adapter.in.frontendconfig..")
            .should().resideInAnyPackage("..audit.adapter.in.rest..")
            .andShould().haveSimpleNameEndingWith("RestController");

    @ArchTest
    static final ArchRule adapterClasses_arePackagePrivate = classes()
            .that().resideInAnyPackage(ADAPTER)
            .and().areTopLevelClasses()
            .and().areNotAssignableTo(JpaRepository.class)
            .and().areNotAnnotatedWith(Repository.class)
            .should().bePackagePrivate();

    @ArchTest
    static final ArchRule adapterLayer_doesNotCallServicesOrImplementationsDirectly = noClasses()
            .that().resideInAnyPackage(ADAPTER)
            .should().dependOnClassesThat()
            .resideInAnyPackage("..audit.application.implementation..", "..audit.application.services..");

    @ArchTest
    static final ArchRule kafkaConsumers_areInTheInboundKafkaAdapter = methods()
            .that().areAnnotatedWith(KafkaListener.class)
            .should().beDeclaredInClassesThat().resideInAnyPackage("..audit.adapter.in.kafka..");

    @ArchTest
    static final ArchRule generatedUiApi_isUsedOnlyByUiRestAdapters = noClasses()
            .that().resideOutsideOfPackages("..audit.adapter.in.rest.ui..", "..audit.api.ui..")
            .should().dependOnClassesThat().resideInAnyPackage("..audit.api.ui..");

    @ArchTest
    static final ArchRule adapters_areNotRepositories = classes()
            .that().resideInAnyPackage("..audit.adapter.in.rest..", "..audit.adapter.out..")
            .and().areNotAssignableTo(JpaRepository.class)
            .and().areNotAnnotatedWith(Repository.class)
            .should().notBePublic();
}
