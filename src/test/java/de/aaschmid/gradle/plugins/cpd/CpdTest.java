package de.aaschmid.gradle.plugins.cpd;

import java.io.File;
import java.util.List;

import de.aaschmid.gradle.plugins.cpd.test.GradleExtension;
import org.gradle.api.InvalidUserDataException;
import org.gradle.api.Project;
import org.gradle.api.Task;
import org.gradle.api.tasks.TaskProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static de.aaschmid.gradle.plugins.cpd.test.TestFileResolver.Lang.JAVA;
import static de.aaschmid.gradle.plugins.cpd.test.TestFileResolver.createProjectFiles;
import static de.aaschmid.gradle.plugins.cpd.test.TestFileResolver.testFile;
import static de.aaschmid.gradle.plugins.cpd.test.TestFileResolver.testFilesRecurseIn;
import static java.util.Arrays.asList;
import static java.util.Collections.singleton;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.of;

@ExtendWith(GradleExtension.class)
class CpdTest {

    @Test
    void Cpd_shouldAllowConfigurationOfDefaultTaskProperties(Project project, TaskProvider<Cpd> cpdCheck) {
        // Given:
        Task dependantTask = project.getTasks().register("dependant").get();

        // When:
        cpdCheck.configure(task -> {
            task.setDependsOn(singleton(dependantTask));
            task.setDescription("Execute me!");
            task.setEnabled(false);
            task.setExcludes(asList("*.kt", "*.txt"));
            task.setGroup("check");
        });

        // Then:
        Cpd actual = cpdCheck.get();
        assertThat(actual.getDependsOn()).containsOnly(dependantTask);
        assertThat(actual.getDescription()).isEqualTo("Execute me!");
        assertThat(actual.getEnabled()).isFalse();
        assertThat(actual.getExcludes()).containsOnly("*.kt", "*.txt");
        assertThat(actual.getGroup()).isEqualTo("check");
    }

    @Test
    void Cpd_shouldAllowConfigurationOfSourceTaskProperties(TaskProvider<Cpd> cpdCheck) {
        // Given:
        cpdCheck.configure(task -> {
            task.exclude("**/literal/*");
            task.exclude("**/*z*.java");
            task.include("**/*2.java");
            task.source(testFile(JAVA, "."));
        });
        Cpd actual = cpdCheck.get();

        // Expect:
        assertThat(actual.getExcludes()).containsOnly("**/literal/*", "**/*z*.java");
        assertThat(actual.getIncludes()).containsOnly("**/*2.java");
        assertThat(actual.getSource()).containsOnly(testFile(JAVA, "de/aaschmid/identifier/Identifier2.java"));
    }

    @Test
    void Cpd_shouldAllowConfigurationOfCpdTaskProperties(Project project, TaskProvider<Cpd> cpdCheck) {
        // Given:
        List<File> expectedPmdClasspath = createProjectFiles(project, "libs/pmd-classpath/");

        // When:
        cpdCheck.configure(task -> {
            task.setDescription("Execute me!");
            task.setGroup("check");

            task.getEncoding().set("ISO-8859-1");
            task.getFailOnError().set(false);
            task.getFailOnViolation().set(false);
            task.getIgnoreAnnotations().set(true);
            task.setIgnoreFailures(true);
            task.getIgnoreIdentifiers().set(true);
            task.getIgnoreLiterals().set(true);
            task.getLanguage().set("cpp");
            task.getMinimumTokenCount().set(10);
            task.getPmdClasspath().setFrom(project.files(expectedPmdClasspath));
            task.getSkipDuplicateFiles().set(true);
            task.getSkipBlocks().set(false);
            task.getSkipBlocksPattern().set("<template|>");
        });

        // Then:
        Cpd actual = cpdCheck.get();
        assertThat(actual.getEncoding().get()).isEqualTo("ISO-8859-1");
        assertThat(actual.getFailOnError().get()).isFalse();
        assertThat(actual.getFailOnViolation().get()).isFalse();
        assertThat(actual.getIgnoreAnnotations().get()).isTrue();
        assertThat(actual.getIgnoreFailures()).isTrue();
        assertThat(actual.getIgnoreIdentifiers().get()).isTrue();
        assertThat(actual.getIgnoreLiterals().get()).isTrue();
        assertThat(actual.getLanguage().get()).isEqualTo("cpp");
        assertThat(actual.getMinimumTokenCount().get()).isEqualTo(10);
        assertThat(actual.getPmdClasspath()).containsExactlyInAnyOrderElementsOf(expectedPmdClasspath);
        assertThat(actual.getSkipDuplicateFiles().get()).isTrue();
        assertThat(actual.getSkipBlocks().get()).isFalse();
        assertThat(actual.getSkipBlocksPattern().get()).isEqualTo("<template|>");
    }

    @Test
    void Cpd_shouldAllowConfigurationOfCpdTaskReportProperties(Project project, TaskProvider<Cpd> cpdCheck) {
        // When:
        cpdCheck.configure(task -> task.reports(reports -> {
            reports.getCsv().getOutputLocation().set(project.file("build/cpdCheck.csv"));
            reports.getCsv().getRequired().set(true);
            reports.getCsv().getSeparator().set(';');
            reports.getCsv().getIncludeLineCount().set(false);

            reports.getText().getOutputLocation().set(project.file("build/cpdCheck.text"));
            reports.getText().getRequired().set(true);
            reports.getText().getLineSeparator().set("-_-");
            reports.getText().getTrimLeadingCommonSourceWhitespaces().set(true);

            reports.getVs().getOutputLocation().set(project.file("cpdCheck.vs"));
            reports.getVs().getRequired().set(true);

            reports.getXml().getOutputLocation().set(project.file("build/reports/cpdCheck.xml"));
            reports.getXml().getRequired().set(false);
            reports.getXml().getEncoding().set("UTF-16");
        }));

        // Then:
        CpdReports actual = cpdCheck.get().getReports();
        assertThat(actual.getCsv().getOutputLocation().get().getAsFile()).isEqualTo(project.file("build/cpdCheck.csv"));
        assertThat(actual.getCsv().getRequired().get()).isTrue();
        assertThat(actual.getCsv().getSeparator().get()).isEqualTo(';');
        assertThat(actual.getCsv().getIncludeLineCount().get()).isFalse();
        assertThat(actual.getText().getOutputLocation().get().getAsFile()).isEqualTo(project.file("build/cpdCheck.text"));
        assertThat(actual.getText().getRequired().get()).isTrue();
        assertThat(actual.getText().getLineSeparator().get()).isEqualTo("-_-");
        assertThat(actual.getText().getTrimLeadingCommonSourceWhitespaces().get()).isTrue();
        assertThat(actual.getVs().getOutputLocation().get().getAsFile()).isEqualTo(project.file("cpdCheck.vs"));
        assertThat(actual.getVs().getRequired().get()).isTrue();
        assertThat(actual.getXml().getOutputLocation().get().getAsFile()).isEqualTo(project.file("build/reports/cpdCheck.xml"));
        assertThat(actual.getXml().getRequired().get()).isFalse();
        assertThat(actual.getXml().getEncoding().get()).isEqualTo("UTF-16");
    }

    @Test
    void Cpd_shouldHaveCorrectTaskInputs(Project project, TaskProvider<Cpd> cpdCheck) {
        // Given:
        cpdCheck.configure(task -> {
            task.reports(report -> {
                report.getText().getOutputLocation().set(project.file("build/cpdCheck.text"));
                report.getText().getRequired().set(true);
            });
            task.source(testFile(JAVA, "de/aaschmid/clazz/"));
        });
        Cpd actual = cpdCheck.get();

        // Expect:
        assertThat(actual.getInputs().getProperties()).hasSize(51);
        assertThat(actual.getInputs().getSourceFiles()).containsExactlyInAnyOrderElementsOf(testFilesRecurseIn(JAVA, "de/aaschmid/clazz"));
    }

    @Test
    void Cpd_shouldHaveCorrectTaskOutputs(Project project, TaskProvider<Cpd> cpdCheck) {
        // Given:
        cpdCheck.configure(task -> {
            task.reports(report -> {
                report.getCsv().getOutputLocation().set(project.file("build/cpd.csv"));
                report.getCsv().getRequired().set(false);
                report.getText().getOutputLocation().set(project.file("cpdCheck.txt"));
                report.getText().getRequired().set(true);
                report.getVs().getOutputLocation().set(project.file("cpd.vs"));
            });
            task.source(testFile(JAVA, "."));
        });
        Cpd actual = cpdCheck.get();

        // Expect:
        assertThat(actual.getOutputs().getFiles()).containsExactlyInAnyOrder(
                project.file("build/cpd.csv"),
                project.file("cpdCheck.txt"),
                project.file("cpd.vs"),
                project.file("build/reports/cpd/cpdCheck.xml")
        );
    }

    @Test
    void Cpd_shouldThrowInvalidUserDataExceptionIfMinimumTokenCountIsMinusOne(TaskProvider<Cpd> cpdCheck) {
        // Given:
        cpdCheck.configure(task -> task.getMinimumTokenCount().set(-1));
        Cpd actual = cpdCheck.get();

        // Expect:
        assertThatThrownBy(() -> actual.getActions().forEach(a -> a.execute(actual)))
                .isInstanceOf(InvalidUserDataException.class)
                .hasMessageMatching("Task 'cpdCheck' requires 'minimumTokenCount' to be greater than zero.");
    }

    @Test
    void Cpd_shouldThrowInvalidUserDataExceptionIfTwoReportsAreEnabled(TaskProvider<Cpd> cpdCheck) {
        // Given:
        cpdCheck.configure(task -> task.reports(report -> {
            report.getCsv().getRequired().set(false);
            report.getText().getRequired().set(false);
            report.getVs().getRequired().set(false);
            report.getXml().getRequired().set(false);
        }));
        Cpd actual = cpdCheck.get();

        // Expect:
        assertThatThrownBy(() -> actual.getActions().forEach(a -> a.execute(actual)))
                .isInstanceOf(InvalidUserDataException.class)
                .hasMessage("Task 'cpdCheck' requires at least one required report.");
    }

    static Arguments[] xmlReportEncoding_shouldFallBackFromReportToTaskToSystemEncoding() {
        return new Arguments[] {
                // @formatter:off
                of("ISO-8859-15",   "ISO-8859-1",   "ISO-8859-1"),
                of(null,            "ISO-8859-1",   "ISO-8859-1"),
                of("ISO-8859-15",   null,           "ISO-8859-15"),
                of(null,            null,           System.getProperty("file.encoding")),
                // @formatter:on
        };
    }

    @ParameterizedTest
    @MethodSource
    void xmlReportEncoding_shouldFallBackFromReportToTaskToSystemEncoding(
            String taskEncoding, String reportEncoding, String expected, TaskProvider<Cpd> cpdCheck) {
        // Given:
        cpdCheck.configure(task -> {
            if (taskEncoding != null) {
                task.getEncoding().set(taskEncoding);
            }
            if (reportEncoding != null) {
                task.getReports().getXml().getEncoding().set(reportEncoding);
            }
        });

        // Expect:
        assertThat(cpdCheck.get().getReports().getXml().getEncoding().get()).isEqualTo(expected);
    }
}
