package com.ourcar.register;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.assertThat;

class ArchitectureTest {

    @Test
    void keepsFrameworksAndUseCaseImplementationsOutOfInnerAdapters() {
        //arrange
        var classes = new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.ourcar.register.account");
        var frameworks = noClasses().that().resideInAnyPackage("..core..", "..interfaceadapter..", "..presenter..")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..",
                        "br.com.caelum..", "..infrastructure..");
        var implementations = noClasses().that().resideInAnyPackage("..interfaceadapter..", "..presenter..")
                .should().dependOnClassesThat().resideInAPackage("..core.usecase");

        //act
        var error = catchThrowable(() -> {
            frameworks.check(classes);
            implementations.check(classes);
        });

        //assert
        assertThat(error).isNull();
    }
}
