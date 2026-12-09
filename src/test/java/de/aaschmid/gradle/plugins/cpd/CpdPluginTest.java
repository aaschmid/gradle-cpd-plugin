package de.aaschmid.gradle.plugins.cpd;

import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Stream;

import de.aaschmid.gradle.plugins.cpd.test.GradleExtension;
import net.sourceforge.pmd.cpd.internal.CpdLanguagePropertiesDefaults;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.Task;
import org.gradle.api.artifacts.Configuration;
import org.gradle.api.artifacts.Configuration.State;
import org.gradle.api.plugins.BasePlugin;
import org.gradle.api.plugins.GroovyPlugin;
import org.gradle.api.plugins.JavaBasePlugin;
import org.gradle.api.plugins.JavaPlugin;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.plugins.ReportingBasePlugin;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.language.base.plugins.LifecycleBasePlugin;
import org.gradle.language.cpp.plugins.CppLibraryPlugin;
import org.gradle.testfixtures.ProjectBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static de.aaschmid.gradle.plugins.cpd.test.TestFileResolver.Lang.JAVA;
import static de.aaschmid.gradle.plugins.cpd.test.TestFileResolver.createProjectFiles;
import static de.aaschmid.gradle.plugins.cpd.test.TestFileResolver.testFile;
import static de.aaschmid.gradle.plugins.cpd.test.TestFileResolver.testFilesRecurseIn;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(GradleExtension.class)
class CpdPluginTest {

    @Test
    void CpdPlugin_shouldApplyRequiredReportingBasePlugin(Project project) {
        project.getPlugins().hasPlugin(ReportingBasePlugin.class);
    }

    @Test
    void CpdPlugin_shouldCreateAndConfigureCpdExtension(CpdExtension cpd) {
        assertThat(cpd.getEncoding().get()).isEqualTo(System.getProperty("file.encoding"));
        assertThat(cpd.getFailOnError().get()).isTrue();
        assertThat(cpd.getFailOnViolation().get()).isTrue();
        assertThat(cpd.getIgnoreAnnotations().get()).isFalse();
        assertThat(cpd.getIgnoreIdentifiers().get()).isFalse();
        assertThat(cpd.isIgnoreFailures()).isFalse();
        assertThat(cpd.getIgnoreLiterals().get()).isFalse();
        assertThat(cpd.getLanguage().get()).isEqualTo("java");
        assertThat(cpd.getMinimumTokenCount().get()).isEqualTo(50);
        assertThat(cpd.getSkipDuplicateFiles().get()).isFalse();
        assertThat(cpd.getSkipBlocks().get()).isTrue();
        assertThat(cpd.getSkipBlocksPattern().get()).isEqualTo(CpdLanguagePropertiesDefaults.DEFAULT_SKIP_BLOCKS_PATTERN);
        assertThat(cpd.getToolVersion()).isEqualTo("7.7.0");
    }

    @Test
    void CpdPlugin_shouldCreateAndConfigureCpdConfiguration(Configuration cpdConfiguration) {
        assertThat(cpdConfiguration).isNotNull();
        assertThat(cpdConfiguration.getDependencies()).isEmpty();
        assertThat(cpdConfiguration.getDescription()).isEqualTo("The CPD libraries to be used for this project.");
        assertThat(cpdConfiguration.getExtendsFrom()).isEmpty();
        assertThat(cpdConfiguration.getState()).isEqualTo(State.UNRESOLVED);
        assertThat(cpdConfiguration.isTransitive()).isTrue();
    }

    @Test
    void CpdPlugin_shouldCreateAndConfigureCpdCheckTaskWithCorrectDefaultValues(Project project, TaskProvider<Cpd> cpdCheck) {
        Cpd t = cpdCheck.get();

        assertThat(t).isInstanceOf(Cpd.class);
        assertThat(t.getDescription()).isEqualTo("Run CPD analysis for all sources");
        assertThat(t.getGroup()).isNull();

        assertThat(t.getEncoding().get()).isEqualTo(System.getProperty("file.encoding"));
        assertThat(t.getFailOnError().get()).isTrue();
        assertThat(t.getFailOnViolation().get()).isTrue();
        assertThat(t.getIgnoreAnnotations().get()).isFalse();
        assertThat(t.getIgnoreFailures()).isFalse();
        assertThat(t.getIgnoreIdentifiers().get()).isFalse();
        assertThat(t.getIgnoreLiterals().get()).isFalse();
        assertThat(t.getLanguage().get()).isEqualTo("java");
        assertThat(t.getMinimumTokenCount().get()).isEqualTo(50);

        assertThat(t.getReports().getCsv().getOutputLocation().get().getAsFile()).isEqualTo(project.file("build/reports/cpd/cpdCheck.csv"));
        assertThat(t.getReports().getCsv().getRequired().get()).isFalse();
        assertThat(t.getReports().getCsv().getSeparator().get()).isEqualTo(CpdCsvFileReport.DEFAULT_SEPARATOR);
        assertThat(t.getReports().getCsv().getIncludeLineCount().get()).isEqualTo(CpdCsvFileReport.DEFAULT_INCLUDE_LINE_COUNT);
        assertThat(t.getReports().getText().getOutputLocation().get().getAsFile()).isEqualTo(project.file("build/reports/cpd/cpdCheck.text"));
        assertThat(t.getReports().getText().getRequired().get()).isFalse();
        assertThat(t.getReports().getText().getLineSeparator().get()).isEqualTo(CpdTextFileReport.DEFAULT_LINE_SEPARATOR);
        assertThat(t.getReports().getText().getTrimLeadingCommonSourceWhitespaces().get())
                .isEqualTo(CpdTextFileReport.DEFAULT_TRIM_LEADING_COMMON_SOURCE_WHITESPACE);
        assertThat(t.getReports().getVs().getOutputLocation().get().getAsFile()).isEqualTo(project.file("build/reports/cpd/cpdCheck.vs"));
        assertThat(t.getReports().getVs().getRequired().get()).isFalse();
        assertThat(t.getReports().getXml().getOutputLocation().get().getAsFile()).isEqualTo(project.file("build/reports/cpd/cpdCheck.xml"));
        assertThat(t.getReports().getXml().getRequired().get()).isTrue();
        assertThat(t.getReports().getXml().getEncoding().get()).isEqualTo(System.getProperty("file.encoding"));

        assertThat(t.getSkipDuplicateFiles().get()).isFalse();
        assertThat(t.getSkipBlocks().get()).isTrue();
        assertThat(t.getSkipBlocksPattern().get()).isEqualTo(CpdLanguagePropertiesDefaults.DEFAULT_SKIP_BLOCKS_PATTERN);

        assertThat(t.getSource()).isEmpty();
    }

    @Test
    void CpdPlugin_shouldConfigureProperDefaultsForAdditionalCpdTask(Project project) {
        Cpd t = project.getTasks().register("cpdCustom", Cpd.class).get();

        // expect:
        assertThat(t).isInstanceOf(Cpd.class);
        assertThat(t.getDescription()).isNull();
        assertThat(t.getGroup()).isNull();

        assertThat(t.getEncoding().get()).isEqualTo(System.getProperty("file.encoding"));
        assertThat(t.getFailOnError().get()).isTrue();
        assertThat(t.getFailOnViolation().get()).isTrue();
        assertThat(t.getIgnoreAnnotations().get()).isFalse();
        assertThat(t.getIgnoreFailures()).isFalse();
        assertThat(t.getIgnoreIdentifiers().get()).isFalse();
        assertThat(t.getIgnoreLiterals().get()).isFalse();
        assertThat(t.getLanguage().get()).isEqualTo("java");
        assertThat(t.getMinimumTokenCount().get()).isEqualTo(50);

        assertThat(t.getReports().getCsv().getOutputLocation().get().getAsFile()).isEqualTo(project.file("build/reports/cpd/cpdCustom.csv"));
        assertThat(t.getReports().getCsv().getRequired().get()).isFalse();
        assertThat(t.getReports().getText().getOutputLocation().get().getAsFile()).isEqualTo(project.file("build/reports/cpd/cpdCustom.text"));
        assertThat(t.getReports().getText().getRequired().get()).isFalse();
        assertThat(t.getReports().getVs().getOutputLocation().get().getAsFile()).isEqualTo(project.file("build/reports/cpd/cpdCustom.vs"));
        assertThat(t.getReports().getVs().getRequired().get()).isFalse();
        assertThat(t.getReports().getXml().getOutputLocation().get().getAsFile()).isEqualTo(project.file("build/reports/cpd/cpdCustom.xml"));
        assertThat(t.getReports().getXml().getRequired().get()).isTrue();

        assertThat(t.getSkipDuplicateFiles().get()).isFalse();
        assertThat(t.getSkipBlocks().get()).isTrue();
        assertThat(t.getSkipBlocksPattern().get()).isEqualTo(CpdLanguagePropertiesDefaults.DEFAULT_SKIP_BLOCKS_PATTERN);

        assertThat(t.getSource()).isEmpty();
    }

    static Stream<Class<? extends Plugin<?>>> CpdPlugin_shouldAddCpdCheckTaskAsDependencyOfCheckLifecycleTaskIfPluginIsApplied() {
        return Stream.of(
                LifecycleBasePlugin.class,
                BasePlugin.class,
                JavaBasePlugin.class,

                JavaPlugin.class,
                GroovyPlugin.class,
                CppLibraryPlugin.class
            );
    }

    @ParameterizedTest
    @MethodSource
    void CpdPlugin_shouldAddCpdCheckTaskAsDependencyOfCheckLifecycleTaskIfPluginIsApplied(Class<? extends Plugin<?>> pluginClass, Project project, TaskProvider<Cpd> cpdCheck) {
        // When:
        project.getPlugins().apply(pluginClass);

        // Then:
        Task check = project.getTasks().getByName("check");

        assertThat(check.getDependsOn()).contains(cpdCheck);
        assertThat(new HashSet<Task>(check.getTaskDependencies().getDependencies(check))).contains(cpdCheck.get());
    }

    @Test
    void CpdPlugin_shouldAddCpdCheckTaskAsDependencyOfCheckLifecycleTaskIfJavaPluginIsApplied(Project project, TaskProvider<Cpd> cpdCheck) {
        // When:
        project.getPlugins().apply(JavaBasePlugin.class);

        project.getExtensions().getByType(JavaPluginExtension.class).getSourceSets().create("tmp", (SourceSet sourceSet) ->
                sourceSet.getJava().srcDir(testFile(JAVA, ".")));

        Task checkTask = project.getTasks().getByName("check");

        // Then:
        Cpd cpdTask = cpdCheck.get();
        assertThat(new HashSet<Task>(checkTask.getTaskDependencies().getDependencies(checkTask))).contains(cpdTask);
        assertThat(cpdTask.getSource()).containsExactlyInAnyOrderElementsOf(testFilesRecurseIn(JAVA, "."));
    }

    @Test
    void CpdPlugin_shouldSetCpdCheckSourceEqualsToMainAndTestSourceSetsIfJavaPluginIsApplied(Project project, TaskProvider<Cpd> cpd) {
        // Given:
        String mainFile = "src/main/java/Clazz.java";
        String testFile = "src/test/java/ClazzTest.java";

        // When:
        project.getPlugins().apply(JavaPlugin.class);
        createProjectFiles(project, mainFile, "src/resources/java/message.properties", testFile);

        project.getExtensions().getByType(JavaPluginExtension.class).getSourceSets().getByName(SourceSet.MAIN_SOURCE_SET_NAME, sourceSet -> {
            sourceSet.getJava().srcDir(testFile(JAVA, "de/aaschmid/annotation"));
            sourceSet.getAllJava().srcDir(testFile(JAVA, "de/aaschmid/clazz"));
            sourceSet.getResources().srcDir(testFile(JAVA, "de/aaschmid/foo"));
        });
        project.getExtensions().getByType(JavaPluginExtension.class).getSourceSets().getByName(SourceSet.TEST_SOURCE_SET_NAME, sourceSet ->
                sourceSet.getJava().srcDir(testFile(JAVA, "de/aaschmid/test")));

        // Then:
        List<File> expected = testFilesRecurseIn(JAVA, "de/aaschmid/annotation", "de/aaschmid/clazz", "de/aaschmid/test");
        expected.add(project.file(mainFile));
        expected.add(project.file(testFile));

        assertThat(cpd.get().getSource()).containsExactlyInAnyOrderElementsOf(expected);
    }

    @Test
    void CpdPlugin_shouldAddSourcesOfSubProjectsEvenIfAppliedOnlyOnParentProject(Project project, TaskProvider<Cpd> cpdCheck) {
        // When:
        Project subProject1 = ProjectBuilder.builder().withName("sub1").withParent(project).build();
        subProject1.getPlugins().apply(JavaPlugin.class);
        createProjectFiles(subProject1, "src/main/java/Clazz.java", "src/test/java/ClazzTest.java");

        Project subProject2 = ProjectBuilder.builder().withName("sub2").withParent(project).build();
        subProject2.getPlugins().apply(GroovyPlugin.class);
        createProjectFiles(subProject2, "src/main/groovy/Clazz.groovy", "src/main/resources/clazz.properties");

        subProject1.getExtensions().getByType(JavaPluginExtension.class).getSourceSets().getByName(SourceSet.MAIN_SOURCE_SET_NAME, sourceSet -> {
            sourceSet.getJava().srcDir(testFile(JAVA, "de/aaschmid/annotation"));
            sourceSet.getAllJava().srcDir(testFile(JAVA, "de/aaschmid/clazz"));
            sourceSet.getResources().srcDir(testFile(JAVA, "de/aaschmid/foo"));
        });
        subProject2.getExtensions().getByType(JavaPluginExtension.class).getSourceSets().getByName(SourceSet.TEST_SOURCE_SET_NAME, sourceSet ->
                sourceSet.getJava().srcDir(testFile(JAVA, "de/aaschmid/test")));

        // Then:
        List<File> expected = testFilesRecurseIn(JAVA, "de/aaschmid/annotation", "de/aaschmid/clazz", "de/aaschmid/test");
        expected.add(subProject1.file("src/main/java/Clazz.java"));
        expected.add(subProject1.file("src/test/java/ClazzTest.java"));
        expected.add(subProject2.file("src/main/groovy/Clazz.groovy"));

        assertThat(cpdCheck.get().getSource()).containsExactlyInAnyOrderElementsOf(expected);

        assertThat(subProject1.getTasks().findByName("cpdCheck")).isNull();
        assertThat(subProject2.getTasks().findByName("cpdCheck")).isNull();
    }

    @Test
    void CpdPlugin_shouldAllowConfigureToolDependenciesExplicitlyViaToolVersionProperty(Project project, CpdExtension cpd, TaskProvider<Cpd> cpdCheck) {
        // Given:
        project.getRepositories().mavenLocal();
        project.getRepositories().mavenCentral();

        // When:
        cpd.setToolVersion("5.2.1");

        // Then:
        assertThat(cpdCheck.get().getPmdClasspath()).anyMatch(file -> file.getName().equals("pmd-core-5.2.1.jar"));
    }

    @Test
    void CpdPlugin_shouldAllowConfigureToolDependenciesExplicitlyViaConfiguration(Project project, TaskProvider<Cpd> cpdCheck) {
        // Given:
        project.getRepositories().mavenLocal();
        project.getRepositories().mavenCentral();

        // When:
        project.getDependencies().add("cpd", "net.sourceforge.pmd:pmd:5.0.2");

        // Then:
        assertThat(cpdCheck.get().getPmdClasspath()).anyMatch(file -> file.getName().equals("pmd-5.0.2.jar"));
    }

    @Test
    void CpdPlugin_shouldAllowConfigureCpdCheckTaskViaCpdExtension(Project project, CpdExtension cpd, TaskProvider<Cpd> cpdCheck) {
        // Given:
        cpd.getEncoding().set("UTF-8");
        cpd.getFailOnError().set(false);
        cpd.getFailOnViolation().set(false);
        cpd.getIgnoreAnnotations().set(true);
        cpd.setIgnoreFailures(true);
        cpd.getIgnoreIdentifiers().set(true);
        cpd.getIgnoreLiterals().set(true);
        cpd.getLanguage().set("ruby");
        cpd.getMinimumTokenCount().set(25);
        cpd.getReportsDirectory().set(project.file("cpd-reports"));
        cpd.getSkipDuplicateFiles().set(true);
        cpd.getSkipBlocks().set(false);
        cpd.getSkipBlocksPattern().set("<|>");

        // When:
        Cpd task = cpdCheck.get();

        // Then:
        assertThat(task.getEncoding().get()).isEqualTo("UTF-8");
        assertThat(task.getFailOnError().get()).isFalse();
        assertThat(task.getFailOnViolation().get()).isFalse();
        assertThat(task.getIgnoreAnnotations().get()).isTrue();
        assertThat(task.getIgnoreFailures()).isTrue();
        assertThat(task.getIgnoreIdentifiers().get()).isTrue();
        assertThat(task.getIgnoreLiterals().get()).isTrue();
        assertThat(task.getLanguage().get()).isEqualTo("ruby");
        assertThat(task.getMinimumTokenCount().get()).isEqualTo(25);
        assertThat(task.getReports().getCsv().getOutputLocation().get().getAsFile()).isEqualTo(project.file("cpd-reports/cpdCheck.csv"));
        assertThat(task.getReports().getText().getOutputLocation().get().getAsFile()).isEqualTo(project.file("cpd-reports/cpdCheck.text"));
        assertThat(task.getReports().getVs().getOutputLocation().get().getAsFile()).isEqualTo(project.file("cpd-reports/cpdCheck.vs"));
        assertThat(task.getReports().getXml().getOutputLocation().get().getAsFile()).isEqualTo(project.file("cpd-reports/cpdCheck.xml"));
        assertThat(task.getSkipDuplicateFiles().get()).isTrue();
        assertThat(task.getSkipBlocks().get()).isFalse();
        assertThat(task.getSkipBlocksPattern().get()).isEqualTo("<|>");
    }

    @Test
    void CpdPlugin_shouldAllowConfigureAdditionalCpdTaskViaExtension(Project project, CpdExtension cpd) {
        // Given:
        cpd.getLanguage().set("php");
        cpd.getMinimumTokenCount().set(250);

        // When:
        Cpd task = project.getTasks().register("cpdCustom", Cpd.class).get();

        // Then:
        assertThat(task.getLanguage().get()).isEqualTo("php");
        assertThat(task.getMinimumTokenCount().get()).isEqualTo(250);
    }
}
