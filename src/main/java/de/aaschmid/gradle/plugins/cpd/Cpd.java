package de.aaschmid.gradle.plugins.cpd;

import javax.inject.Inject;
import java.util.ArrayList;
import java.util.List;

import de.aaschmid.gradle.plugins.cpd.internal.CpdReportsImpl;
import de.aaschmid.gradle.plugins.cpd.internal.worker.CpdAction;
import de.aaschmid.gradle.plugins.cpd.internal.worker.CpdWorkParameters;
import de.aaschmid.gradle.plugins.cpd.internal.worker.CpdWorkParameters.Report;
import groovy.lang.Closure;
import groovy.lang.DelegatesTo;
import org.gradle.api.Action;
import org.gradle.api.InvalidUserDataException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.FileTree;
import org.gradle.api.model.ObjectFactory;
import org.gradle.api.provider.Property;
import org.gradle.api.reporting.Reporting;
import org.gradle.api.reporting.SingleFileReport;
import org.gradle.api.tasks.CacheableTask;
import org.gradle.api.tasks.Classpath;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.Nested;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.SkipWhenEmpty;
import org.gradle.api.tasks.SourceTask;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.VerificationTask;
import org.gradle.workers.WorkerExecutor;


/**
 * Runs static code/paste (= duplication) detection on supplied source code files and generates a report of duplications found.
 * <p>
 * Sample:
 *
 * <pre>
 * apply plugin: 'cpd'
 *
 * task cpd(type: Cpd, description: 'Copy/Paste detection for all Ruby scripts') {
 *
 *     // change language of cpd to Ruby
 *     language = 'ruby'
 *
 *     // set minimum token count causing a duplication warning
 *     minimumTokenCount = 10
 *
 *     // enable CSV reports and customize outputLocation, disable xml report
 *     reports {
 *         csv {
 *             required = true
 *             outputLocation = file("${buildDir}/cpd.csv")
 *         }
 *         xml.required = false
 *     }
 *
 *     // explicitly include all Ruby files and exclude tests
 *     include '**.rb'
 *     exclude '**Test*'
 *
 *     // set source for running duplication check on
 *     source = files('src/ruby')
 * }
 * </pre>
 *
 * @see CpdPlugin
 */
@CacheableTask
public abstract class Cpd extends SourceTask implements VerificationTask, Reporting<CpdReports> {

    private final WorkerExecutor workerExecutor;
    private final CpdReports reports;

    @Inject
    public Cpd(ObjectFactory objectFactory, WorkerExecutor workerExecutor) {
        this.reports = objectFactory.newInstance(CpdReportsImpl.class, this);
        this.workerExecutor = workerExecutor;
    }

    @TaskAction
    public void run() {
        checkTaskState();

        workerExecutor
                .classLoaderIsolation(action -> action.getClasspath().setFrom(getPmdClasspath()))
                .submit(CpdAction.class, getCpdWorkParameters());
    }

    private void checkTaskState() {
        if (getMinimumTokenCount().get() <= 0) {
            throw new InvalidUserDataException(String.format("Task '%s' requires 'minimumTokenCount' to be greater than zero.", getName()));
        }
        if (getReports().getEnabledReports().isEmpty()) {
            throw new InvalidUserDataException(String.format("Task '%s' requires at least one required report.", getName()));
        }
    }

    private Action<CpdWorkParameters> getCpdWorkParameters() {
        return parameters -> {
            parameters.getEncoding().set(getEncoding());
            parameters.getFailOnError().set(getFailOnError());
            parameters.getFailOnViolation().set(getFailOnViolation());
            parameters.getIgnoreAnnotations().set(getIgnoreAnnotations());
            parameters.getIgnoreFailures().set(getIgnoreFailures());
            parameters.getIgnoreIdentifiers().set(getIgnoreIdentifiers());
            parameters.getIgnoreLiterals().set(getIgnoreLiterals());
            parameters.getLanguage().set(getLanguage());
            parameters.getMinimumTokenCount().set(getMinimumTokenCount());
            parameters.getSkipBlocks().set(getSkipBlocks());
            parameters.getSkipBlocksPattern().set(getSkipBlocksPattern());
            parameters.getSkipDuplicateFiles().set(getSkipDuplicateFiles());
            parameters.getSourceFiles().setFrom(getSource().getFiles());
            parameters.getReportParameters().set(createReportParameters(getReports()));
        };
    }

    private List<Report> createReportParameters(CpdReports reports) {
        List<Report> result = new ArrayList<>();
        for (SingleFileReport report : reports) {
            if (!report.getRequired().get()) {
                continue;
            }

            if (report instanceof CpdCsvFileReport) {
                Character separator = ((CpdCsvFileReport) report).getSeparator().get();
                boolean includeLineCount = ((CpdCsvFileReport) report).getIncludeLineCount().get();
                result.add(new Report.Csv(report.getOutputLocation().get().getAsFile(), separator, includeLineCount));

            } else if (report instanceof CpdTextFileReport) {
                String lineSeparator = ((CpdTextFileReport) report).getLineSeparator().get();
                boolean trimLeadingCommonSourceWhitespaces =
                        ((CpdTextFileReport) report).getTrimLeadingCommonSourceWhitespaces().get();
                result.add(new Report.Text(report.getOutputLocation().get().getAsFile(), lineSeparator, trimLeadingCommonSourceWhitespaces));

            } else if (report.getName().equals("vs")) {
                result.add(new Report.Vs(report.getOutputLocation().get().getAsFile()));

            } else if (report instanceof CpdXmlFileReport) {
                String encoding = ((CpdXmlFileReport) report).getEncoding().get();
                result.add(new Report.Xml(report.getOutputLocation().get().getAsFile(), encoding));

            } else {
                throw new IllegalArgumentException(String.format("Report of type '%s' not available.", report.getClass().getSimpleName()));
            }
        }
        return result;
    }

    @Override
    @InputFiles
    @SkipWhenEmpty
    @PathSensitive(PathSensitivity.RELATIVE)
    public FileTree getSource() {
        return super.getSource();
    }

    @Override
    public CpdReports reports(@DelegatesTo(value = CpdReports.class, strategy = Closure.DELEGATE_FIRST) Closure closure) {
        return reports(report -> {
            Closure<?> cl = (Closure<?>) closure.clone();
            cl.setResolveStrategy(Closure.DELEGATE_FIRST);
            cl.setDelegate(report);
            cl.call(report);
        });
    }

    @Override
    @Nested
    public CpdReports getReports() {
        return reports;
    }

    @Override
    public CpdReports reports(Action<? super CpdReports> action) {
        action.execute(this.reports);
        return this.reports;
    }

    /**
     * The character set encoding (e.g., UTF-8) to use when reading the source code files but also when producing the report; defaults to
     * {@link CpdExtension#getEncoding()}.
     * <p>
     * Example: {@code encoding = UTF-8}
     *
     * @return the charset encoding
     */
    @Input
    public abstract Property<String> getEncoding();

    /**
     * Ignore annotations because more and more modern frameworks use annotations on classes and methods which can be very redundant and
     * causes false positives.
     * <p>
     * Example: {@code ignoreAnnotations = true}
     *
     * @return if annotations should be ignored
     */
    @Input
    public abstract Property<Boolean> getIgnoreAnnotations();

    /**
     * Whether or not to allow the build to continue if there are warnings.
     * <p>
     * Example: {@code ignoreFailures = true} {@inheritDoc}
     */
    @Override
    @Input
    public boolean getIgnoreFailures() {
        return getIgnoreFailuresProperty().get();
    }

    @Override
    public void setIgnoreFailures(boolean ignoreFailures) {
        getIgnoreFailuresProperty().set(ignoreFailures);
    }

    /** {@link VerificationTask} mandates a plain {@code boolean} accessor, so the lazy value is held separately. */
    @Internal
    protected abstract Property<Boolean> getIgnoreFailuresProperty();

    /**
     * Option if CPD should ignore identifiers differences, i.e. variable names, methods names, and so forth, when evaluating a duplicate
     * block.
     * <p>
     * Example: {@code ignoreIdentifiers = true}
     *
     * @return whether identifiers should be ignored
     */
    @Input
    public abstract Property<Boolean> getIgnoreIdentifiers();

    /**
     * Option if CPD should ignore literal value differences when evaluating a duplicate block. This means e.g. that {@code foo=42;} and
     * {@code foo=43;} will be seen as equivalent.
     * <p>
     * Example: {@code ignoreLiterals = true}
     *
     * @return whether literals should be ignored
     */
    @Input
    public abstract Property<Boolean> getIgnoreLiterals();

    /**
     * Flag to select the appropriate language.
     * <p>
     * Example: {@code language = 'java'}
     *
     * @return used language
     */
    @Input
    public abstract Property<String> getLanguage();

    /**
     * A positive integer indicating the minimum token count to trigger a CPD match; defaults to {@link
     * CpdExtension#getMinimumTokenCount()}.
     * <p>
     * Example: {@code minimumTokenCount = 25}
     *
     * @return the minimum token count
     */
    @Input
    public abstract Property<Integer> getMinimumTokenCount();

    /**
     * The classpath containing the PMD library which contains the CPD library to be used.
     *
     * @return CPD libraries classpath
     */
    @Classpath
    public abstract ConfigurableFileCollection getPmdClasspath();

    /**
     * Ignore multiple copies of files of the same name and length in comparison.
     * <p>
     * Example: {@code skipDuplicateFiles = true}
     *
     * @return whether duplicate files should be skipped
     */
    @Input
    public abstract Property<Boolean> getSkipDuplicateFiles();

    /**
     * Whether CPD should exit with status 4 (the default behavior, true)
     * if violations are found or just with 0 (to not break the build, e.g.).
     * <p>
     * Example: {@code failOnError = false}
     *
     * @return whether CPD should fail on error
     */
    @Input
    public abstract Property<Boolean> getFailOnError();

    /**
     * Whether PMD should exit with status 5 (the default behavior, true) if
     * recoverable errors occurred or just with 0 (to not break the build,
     * e.g. if the validation check fails).
     * <p>
     * Example: {@code failOnViolation = false}
     *
     * @return whether CPD should fail on violation
     */
    @Input
    public abstract Property<Boolean> getFailOnViolation();

    /**
     * Enables or disables skipping of blocks configured by {@link #getSkipBlocksPattern()}.
     * <p>
     * Example: {@code skipBlocks = false}
     *
     * @return whether blocks should be skipped by a given pattern
     * @see #getSkipBlocksPattern()
     */
    @Input
    public abstract Property<Boolean> getSkipBlocks();

    /**
     * Configures the pattern, to find the blocks to skip if enabled using {@link #getSkipBlocks()}. It is a {@link String} property and
     * contains of two parts, separated by {@code '|'}. The first part is the start pattern, the second part is the ending pattern.
     * <p>
     * Example: {@code skipBlocksPattern = '#include <|>'}
     *
     * @return the pattern used to skip blocks
     * @see #getSkipBlocks()
     */
    @Input
    public abstract Property<String> getSkipBlocksPattern();
}
