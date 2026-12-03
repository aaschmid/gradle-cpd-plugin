package de.aaschmid.gradle.plugins.cpd;

import java.util.Optional;

import org.gradle.api.Incubating;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.Task;
import org.gradle.api.artifacts.Configuration;
import org.gradle.api.execution.TaskExecutionGraph;
import org.gradle.api.logging.Logger;
import org.gradle.api.logging.Logging;
import org.gradle.api.plugins.JavaBasePlugin;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.plugins.JvmEcosystemPlugin;
import org.gradle.api.plugins.ReportingBasePlugin;
import org.gradle.api.provider.ProviderFactory;
import org.gradle.api.reporting.ReportingExtension;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.language.base.plugins.LifecycleBasePlugin;

import static java.util.Collections.reverseOrder;

/**
 * A plugin for the finding duplicate code using <a href="http://pmd.sourceforge.net/cpd-usage.html">CPD</a> source code analyzer (which is
 * a part of <a href="http://pmd.sourceforge.net/">PMD</a>).
 * <p>
 * Creates and registers a {@code cpd} extension with the default task options for every task of type {@link Cpd}.
 * <p>
 * Declares a {@code cpd} configuration which needs to be configured with the
 * <a href="http://pmd.sourceforge.net/">PMD</a> library containing the
 * <a href="http://pmd.sourceforge.net/cpd-usage.html">CPD</a> library to be used.
 * <p>
 * A {@link Cpd} task named {@code cpd} is created and configured with default options. It can be further configured to analyze the source
 * code you want, e.g. {@code source = project.files('src')}.
 * <p>
 * The created {@link Cpd} task is added to the {@code check} lifecycle task of {@link LifecycleBasePlugin} if it is also applied, e.g.
 * using {@link org.gradle.api.plugins.JavaPlugin}.
 * <p>
 * Sample:
 *
 * <pre>
 * apply plugin: 'cpd'
 *
 * repositories{
 *     mavenCentral()
 * }
 *
 * cpd {
 *     minimumTokenCount = 25
 *     // As PMD was split with v5.2.0 and CPD has moved to 'pmd-core', 'toolVersion' is just available for 5.2.0 and higher
 *     toolVersion = 5.2.1
 * }
 *
 * tasks.cpd {
 *     allprojects.findAll{ p -&gt; p.hasProperty('sourceSets') }.each{ p -&gt;
 *         p.sourceSets.all{ sourceSet -&gt; source sourceSet.allJava }
 *     }
 * }
 * </pre>
 *
 * @see CpdExtension
 * @see Cpd
 */
@Incubating
public class CpdPlugin implements Plugin<Project> {

    private static final Logger logger = Logging.getLogger(CpdPlugin.class);
    private static final String TASK_NAME_CPD_CHECK = "cpdCheck";

    @Override
    public void apply(Project project) {
        project.getPlugins().apply(ReportingBasePlugin.class);
        project.getPlugins().apply(JvmEcosystemPlugin.class);

        CpdExtension extension = createExtension(project);
        createConfiguration(project, extension);

        setupTaskDefaults(project, extension);
        createTask(project);

        checkThatCpdCheckWasAutomaticallyAddedToTaskGraphOrWarn(project);
    }

    private CpdExtension createExtension(Project project) {
        CpdExtension extension = project.getExtensions().create("cpd", CpdExtension.class);
        extension.setToolVersion("7.7.0");
        extension.getEncoding().convention(project.getProviders().systemProperty("file.encoding"));
        extension.getFailOnError().convention(true);
        extension.getFailOnViolation().convention(true);
        extension.getIgnoreAnnotations().convention(false);
        extension.getIgnoreIdentifiers().convention(false);
        extension.getIgnoreLiterals().convention(false);
        extension.getLanguage().convention("java");
        extension.getMinimumTokenCount().convention(50);
        extension.getSkipDuplicateFiles().convention(false);
        extension.getSkipBlocks().convention(true);
        extension.getSkipBlocksPattern().convention("#if 0|#endif");
        extension.getReportsDirectory().convention(
                project.getExtensions().getByType(ReportingExtension.class).getBaseDirectory().dir("cpd"));
        return extension;
    }

    private void createConfiguration(Project project, CpdExtension extension) {
        Configuration configuration = project.getConfigurations().create("cpd");
        configuration.setDescription("The CPD libraries to be used for this project.");
        configuration.setTransitive(true);

        configuration.defaultDependencies(d ->
                d.add(project.getDependencies().create("net.sourceforge.pmd:pmd-dist:" + extension.getToolVersion())));
    }

    /** Set up task defaults for every created {@link Cpd} task. */
    private void setupTaskDefaults(Project project, CpdExtension extension) {
        ProviderFactory providers = project.getProviders();
        project.getTasks().withType(Cpd.class).configureEach(task -> {
            task.getEncoding().convention(extension.getEncoding());
            task.getFailOnError().convention(extension.getFailOnError());
            task.getFailOnViolation().convention(extension.getFailOnViolation());
            task.getIgnoreAnnotations().convention(extension.getIgnoreAnnotations());
            task.getIgnoreIdentifiers().convention(extension.getIgnoreIdentifiers());
            task.getIgnoreFailuresProperty().convention(providers.provider(extension::isIgnoreFailures));
            task.getIgnoreLiterals().convention(extension.getIgnoreLiterals());
            task.getLanguage().convention(extension.getLanguage());
            task.getMinimumTokenCount().convention(extension.getMinimumTokenCount());
            task.getPmdClasspath().convention(project.getConfigurations().named("cpd"));
            task.getSkipDuplicateFiles().convention(extension.getSkipDuplicateFiles());
            task.getSkipBlocks().convention(extension.getSkipBlocks());
            task.getSkipBlocksPattern().convention(extension.getSkipBlocksPattern());

            task.getReports().all(report -> {
                report.getRequired().convention("xml".equals(report.getName()));
                report.getOutputLocation().convention(
                        extension.getReportsDirectory().file(task.getName() + "." + report.getName()));
                if (report instanceof CpdXmlFileReport) {
                    ((CpdXmlFileReport) report).getEncoding().convention(task.getEncoding());
                }
            });
        });
    }

    private void createTask(Project project) {
        TaskProvider<Cpd> taskProvider = project.getTasks().register(TASK_NAME_CPD_CHECK, Cpd.class, task -> {
            task.setDescription("Run CPD analysis for all sources");
            project.getAllprojects().forEach(p ->
                    p.getPlugins().withType(JavaBasePlugin.class, plugin ->
                            p.getExtensions().getByType(JavaPluginExtension.class).getSourceSets().all(sourceSet ->
                                    sourceSet.getAllJava().getSrcDirs().forEach(task::source)
                            )
                    )
            );
        });

        project.getPlugins().withType(LifecycleBasePlugin.class, plugin ->
                project.getTasks().named(LifecycleBasePlugin.CHECK_TASK_NAME).configure(t -> t.dependsOn(taskProvider)));
    }

    private void checkThatCpdCheckWasAutomaticallyAddedToTaskGraphOrWarn(Project project) {
        project.getGradle().getTaskGraph().whenReady(graph -> {
            String projectPath = (project.getRootProject() == project) ? project.getPath() : project.getPath() + ":";
            if (!graph.hasTask(projectPath + TASK_NAME_CPD_CHECK)) {
                logWarningIfCheckTaskOnTaskGraph(project, graph);
            }
        });
    }

    private void logWarningIfCheckTaskOnTaskGraph(Project project, TaskExecutionGraph graph) {
        if (logger.isWarnEnabled()) {
            Optional<Task> lastCheckTask = graph.getAllTasks().stream().sorted(reverseOrder())
                    .filter(t -> t.getName().endsWith(LifecycleBasePlugin.CHECK_TASK_NAME)).findFirst();
            if (lastCheckTask.isPresent()) { // it is possible to just execute a task before "check", e.g. "compileJava"
                Task task = lastCheckTask.get();
                String message = "\n" +
                        "WARNING: Due to the absence of '" + LifecycleBasePlugin.class.getSimpleName() +
                        "' on " + project + " the task ':" + TASK_NAME_CPD_CHECK +
                        "' could not be added to task graph. Therefore CPD will not be executed. To prevent this, manually add a task dependency of ':" +
                        TASK_NAME_CPD_CHECK + "' to a '" + LifecycleBasePlugin.CHECK_TASK_NAME +
                        "' task of a subproject.\n" +
                        "1) Directly to " + task.getProject() + ":\n" +
                        "    " + task.getName() + ".dependsOn(':" + TASK_NAME_CPD_CHECK + "')\n" +
                        "2) Indirectly, e.g. via " + project + ":\n" +
                        "    project('" + task.getProject().getPath() + "') {\n" +
                        "        plugins.withType(LifecycleBasePlugin) { // <- just required if 'java' plugin is applied within subproject\n" +
                        "            " + task.getName() + ".dependsOn(" + TASK_NAME_CPD_CHECK + ")\n" +
                        "        }\n" +
                        "    }\n";
                logger.warn(message);
            }
        }
    }
}
