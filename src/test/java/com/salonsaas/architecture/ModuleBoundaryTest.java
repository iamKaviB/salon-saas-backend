package com.salonsaas.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class ModuleBoundaryTest {

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.salonsaas");
    }

    // ---- auth module internal packages must not leak ----

    @Test
    void auth_domain_not_accessed_from_outside_auth() {
        ArchRule rule = noClasses()
                .that().resideOutsideOfPackages("com.salonsaas.auth..")
                .should().accessClassesThat()
                .resideInAPackage("com.salonsaas.auth.domain..");
        rule.check(classes);
    }

    @Test
    void auth_infrastructure_not_accessed_from_outside_auth() {
        ArchRule rule = noClasses()
                .that().resideOutsideOfPackages("com.salonsaas.auth..")
                .should().accessClassesThat()
                .resideInAPackage("com.salonsaas.auth.infrastructure..");
        rule.check(classes);
    }

    // ---- tenant module internal packages must not leak ----

    @Test
    void tenant_domain_not_accessed_from_outside_tenant() {
        ArchRule rule = noClasses()
                .that().resideOutsideOfPackages("com.salonsaas.tenant..")
                .should().accessClassesThat()
                .resideInAPackage("com.salonsaas.tenant.domain..");
        rule.check(classes);
    }

    @Test
    void tenant_infrastructure_not_accessed_from_outside_tenant() {
        ArchRule rule = noClasses()
                .that().resideOutsideOfPackages("com.salonsaas.tenant..")
                .should().accessClassesThat()
                .resideInAPackage("com.salonsaas.tenant.infrastructure..");
        rule.check(classes);
    }

    // ---- controllers only depend on their own module's application interfaces ----

    @Test
    void auth_controller_does_not_depend_on_tenant_application() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.salonsaas.auth.api..")
                .should().accessClassesThat()
                .resideInAPackage("com.salonsaas.tenant.application..");
        rule.check(classes);
    }

    @Test
    void tenant_controller_does_not_depend_on_auth_application() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.salonsaas.tenant.api..")
                .should().accessClassesThat()
                .resideInAPackage("com.salonsaas.auth.application..");
        rule.check(classes);
    }

    // ---- no module imports another module's infrastructure ----

    @Test
    void no_cross_module_infrastructure_imports() {
        ArchRule authInfraNotImportedByTenant = noClasses()
                .that().resideInAPackage("com.salonsaas.tenant..")
                .should().accessClassesThat()
                .resideInAPackage("com.salonsaas.auth.infrastructure..");

        ArchRule tenantInfraNotImportedByAuth = noClasses()
                .that().resideInAPackage("com.salonsaas.auth.api..")
                .should().accessClassesThat()
                .resideInAPackage("com.salonsaas.tenant.infrastructure..");

        authInfraNotImportedByTenant.check(classes);
        tenantInfraNotImportedByAuth.check(classes);
    }
}
