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
            "ecms..presentation..",
            "ecms..infrastructure..")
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
        .haveSimpleNameEndingWith("Dao")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage("ecms..domain..", "ecms..presentation..", "ecms..infrastructure..")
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
        .resideInAPackage("ecms..presentation..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage("ecms..infrastructure.persistence..", "ecms..application.ports..")
        .check(classes);
  }

  @Test
  void domainNeverImportsApplication() {
    noClasses()
        .that()
        .resideInAPackage("ecms..domain..")
        .should()
        .dependOnClassesThat()
        .resideInAPackage("ecms..application..")
        .check(classes);
  }

  @Test
  void everyUseCasePairsAnImmutableInputWithOneEntryPoint() throws Exception {
    var root = java.nio.file.Path.of("src/main/java");
    try (var files = java.nio.file.Files.walk(root)) {
      for (var file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
        var name =
            root.relativize(file)
                .toString()
                .replace(java.io.File.separatorChar, '.')
                .replaceFirst("[.]java$", "");
        if (!name.matches(".*[.]application[.](commands|queries)[.].*")) continue;
        var clazz = Class.forName(name);
        var simple = clazz.getSimpleName();
        if (simple.endsWith("Handler")) {
          var methods =
              java.util.Arrays.stream(clazz.getDeclaredMethods())
                  .filter(m -> java.lang.reflect.Modifier.isPublic(m.getModifiers()))
                  .toList();
          org.junit.jupiter.api.Assertions.assertEquals(1, methods.size(), name);
          var method = methods.getFirst();
          org.junit.jupiter.api.Assertions.assertEquals("execute", method.getName(), name);
          var input = method.getParameterTypes()[0];
          org.junit.jupiter.api.Assertions.assertTrue(
              input.isRecord() && input.getPackageName().equals(clazz.getPackageName()), name);
          org.junit.jupiter.api.Assertions.assertFalse(
              method.getGenericReturnType().getTypeName().contains("java.util.Map"), name);
        } else {
          org.junit.jupiter.api.Assertions.assertTrue(clazz.isRecord(), name);
          Class.forName(
              name.endsWith("Command")
                  ? name.substring(0, name.length() - 7) + "Handler"
                  : name + "Handler");
        }
      }
    }
  }
}
