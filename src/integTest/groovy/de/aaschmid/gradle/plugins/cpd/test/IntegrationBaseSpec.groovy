package de.aaschmid.gradle.plugins.cpd.test

import de.aaschmid.gradle.plugins.cpd.test.TestFileResolver.Lang
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.UnexpectedBuildResultException
import spock.lang.Specification
import spock.lang.TempDir

import java.nio.file.Path

import static de.aaschmid.gradle.plugins.cpd.test.TestFileResolver.*
import static org.gradle.testkit.runner.internal.PluginUnderTestMetadataReading.*

abstract class IntegrationBaseSpec extends Specification {

    @TempDir
    protected Path testProjectDir

    protected File buildFile
    protected File settingsFile

    /** Paths are embedded into generated Groovy build scripts, where a native backslash would be read as an escape. */
    private static String scriptPath(File file) {
        return file.absolutePath.replace(File.separator, '/')
    }

    protected static String testPath(Lang lang, String...relativePaths) {
        return "['${relativePaths.collect{scriptPath(testFile(lang, it))}.join("', '")}']"
    }

    def setup() {
        buildFile = testProjectDir.resolve('build.gradle').toFile()
        settingsFile = testProjectDir.resolve('settings.gradle').toFile()
    }

    protected File withSubProjects(String... subProjects) {
        if (subProjects.length > 0) {
            // Gradle 9 rejects 'include' of a project whose directory does not exist
            subProjects.each { testProjectDir.resolve(it).toFile().mkdirs() }
            settingsFile << """
                include '${subProjects.join("', '")}'
            """.stripIndent()
        }
        return settingsFile
    }

    protected File buildFileWithPluginAndRepos(List<String> additionalPlugins = [ ], boolean addRepositories = true) {
        buildFile << """
            plugins {
                id 'de.aaschmid.cpd'
                ${additionalPlugins.collect{ "id '${it}'" }.join("\n                ")}
            }
            """.stripIndent()
        if (addRepositories) {
            buildFile << """
                repositories {
                    mavenLocal()
                    mavenCentral()
                }
                """.stripIndent()
        }
        return buildFile
    }

    protected File file(String pathWithinProjectFolder) {
        return testProjectDir.resolve(pathWithinProjectFolder).toFile()
    }

    /** Reports embed native file paths, so separators are normalised to '/' to keep assertions platform independent. */
    protected static String reportText(File report) {
        return report.text.replace(File.separator, '/')
    }

    protected BuildResult runWithoutPluginClasspath(String... arguments) {
        try {
            return GradleRunner.create()
                    .withProjectDir(testProjectDir.toFile())
                    .withArguments(arguments)
                    .build()
        } catch (UnexpectedBuildResultException e) {
            return e.buildResult
        }
    }

    protected BuildResult run(String... arguments) {
        try {
            return GradleRunner.create()
                    .withProjectDir(testProjectDir.toFile())
                    .withArguments(arguments)
                    .withPluginClasspath()
                    .build()
        } catch (UnexpectedBuildResultException e) {
            return e.buildResult
        }
    }

    /**
     * As the Gradle test kit does not support the old plugin mechanism, this method generates a {@code buildscript}
     * code block with the same dependencies as {@link org.gradle.testkit.runner.GradleRunner#withPluginClasspath()} or
     * {@link org.gradle.testkit.runner.internal.PluginUnderTestMetadataReading#readImplementationClasspath()}, respectively. Classpath is also filtered by
     * provided PMD dependencies.
     * <p>
     * <b>Note:</b> While debugging the problem appears to be that the used {@link org.gradle.api.plugins.PluginManager}
     * (=> {@link org.gradle.api.internal.plugins.DefaultPluginManager}) does not get the correct
     * {@link org.gradle.api.internal.plugins.PluginRegistry} containing the correct
     * {@link org.gradle.api.internal.initialization.ClassLoaderScope} with the injected classpath dependencies ... :-(
     *
     * @return a{@link String} containing all the dependencies which {@link org.gradle.testkit.runner.GradleRunner#withPluginClasspath()} uses
     */
    protected static createBuildScriptWithClasspathOfGradleTestKitMechanism() {
        """\
            buildscript {
                dependencies {
                    classpath files(
                        '${readImplementationClasspath()
                               .findAll{ !it.path.contains("net.sourceforge.pmd") }
                               .collect{ scriptPath(it) }
                               .join("',\n                        '")
                        }'
                    )
                }
            }
            """.stripIndent()
    }
}
