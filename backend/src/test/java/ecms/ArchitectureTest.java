package ecms;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.*;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

class ArchitectureTest {
  private final JavaClasses classes = new ClassFileImporter().importPackages("ecms");

  @Test
  void coreHasNoFrameworkOrInfrastructureDependencies() {
    noClasses()
        .that()
        .resideInAnyPackage("ecms..domain..", "ecms..application..", "ecms.shared..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage(
            "org.springframework..",
            "jakarta..",
            "com.fasterxml..",
            "java.sql..",
            "javax.sql..",
            "ecms.infrastructure..",
            "ecms.bootstrap..",
            "ecms..adapter..")
        .check(classes);
  }

  @Test
  void businessModulesHaveNoSiblingSourceDependencies() {
    for (String own : new String[] {"identity", "planning", "participation"})
      for (String other : new String[] {"identity", "planning", "participation"})
        if (!own.equals(other))
          noClasses()
              .that()
              .resideInAPackage("ecms." + own + "..")
              .should()
              .dependOnClassesThat()
              .resideInAPackage("ecms." + other + "..")
              .check(classes);
  }

  @Test
  void queryPortsDoNotUseWriteAggregates() {
    noClasses()
        .that()
        .resideInAPackage("ecms..application..")
        .and()
        .haveSimpleNameEndingWith("Read")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage("ecms..domain..", "ecms..adapter..")
        .check(classes);
  }

  @Test
  void productionBusinessPackagesAreAcyclic() {
    slices().matching("ecms.(*)..").should().beFreeOfCycles().check(classes);
  }

  @Test
  void webAdaptersDoNotCallJdbc() {
    noClasses()
        .that()
        .resideInAPackage("ecms..adapter.web..")
        .should()
        .dependOnClassesThat()
        .resideInAPackage("ecms..adapter.jdbc..")
        .check(classes);
  }
}
