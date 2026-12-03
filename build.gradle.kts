import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter

plugins {
    groovy
    jacoco

    `java-gradle-plugin`

    alias(libs.plugins.plugin.publish)
}

description = "Gradle plugin to find duplicate code using PMDs copy/paste detection (= CPD)"
group = "de.aaschmid"
version = "4.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    compileOnly(libs.pmd.dist)
}

testing {
    suites {
        getByName<JvmTestSuite>("test") {
            useJUnitJupiter(libs.versions.junit)
            dependencies {
                implementation(libs.pmd.dist)
                implementation(libs.assertj.core)
                implementation(libs.mockito.core)
                implementation(libs.mockito.junit.jupiter)
            }
        }

        register<JvmTestSuite>("integTest") {
            useSpock(libs.versions.spock)
            dependencies {
                implementation(project())
                implementation(libs.assertj.core)
            }
            sources {
                // 'integTest' reuses TestFileResolver and friends from the 'test' source set
                compileClasspath += sourceSets.test.get().output
                runtimeClasspath += sourceSets.test.get().output
            }
            targets.configureEach {
                testTask {
                    inputs.files(tasks.jar)
                    shouldRunAfter(tasks.test)
                }
            }
        }
    }
}

java {
    withJavadocJar()
    withSourcesJar()
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

tasks {
    withType<JavaCompile>().configureEach {
        options.release = 17
        options.compilerArgs.addAll(listOf("-Xlint:deprecation", "-Xlint:unchecked"))
    }

    named<Javadoc>("javadoc") {
        (options as StandardJavadocDocletOptions).addBooleanOption("html5", true)
    }

    jar {
        manifest {
            val now = LocalDate.now()
            val today = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))

            attributes(
                    "Built-By" to "Gradle ${gradle.gradleVersion}",
                    "Built-Date" to today, // using now would destroy incremental build feature
                    "Specification-Title" to "gradle-cpd-plugin",
                    "Specification-Version" to project.version,
                    "Specification-Vendor" to "Andreas Schmid, service@aaschmid.de",
                    "Implementation-Title" to "gradle-cpd-plugin",
                    "Implementation-Version" to project.version,
                    "Implementation-Vendor" to "Andreas Schmid, service@aaschmid.de"
            )
        }
    }

    withType<Test>().configureEach {
        testLogging {
            exceptionFormat = TestExceptionFormat.FULL
        }
    }

    check {
        dependsOn(testing.suites.named("integTest"))
    }

    jacocoTestReport {
        val testTasks = withType(Test::class)
        // Spread so that the 'Task...' overload resolves each task's JaCoCo exec file instead of its task outputs
        executionData(*testTasks.toTypedArray())
        reports {
            xml.required = true
            html.required = false
        }
        dependsOn(testTasks)
    }
}

gradlePlugin {
    website = "https://github.com/aaschmid/gradle-cpd-plugin"
    vcsUrl = "https://github.com/aaschmid/gradle-cpd-plugin"

    testSourceSets(
            testing.suites.named<JvmTestSuite>("test").get().sources,
            testing.suites.named<JvmTestSuite>("integTest").get().sources,
    )

    plugins {
        create("cpd") {
            id = "de.aaschmid.cpd"
            implementationClass = "de.aaschmid.gradle.plugins.cpd.CpdPlugin"
            displayName = "Gradle CPD plugin"
            description = "A Gradle plugin to find duplicate code using PMDs copy/paste detection (= CPD)."
            tags = listOf("duplicates", "cpd", "copy-paste-detection")
        }
    }
}

// -- sign and publish artifacts -------------------------------------------------------------------------------------

// Steps:
//   0. Set correct artifact version above, commit and create a tag prefixed with "v"
//   1. Prepare ~/.gradle/gradle.properties in order to contain signing keys and required passwords for publishing
//   2. "./gradlew build publishPlugin"
//   3. Finish milestone and release on Github
