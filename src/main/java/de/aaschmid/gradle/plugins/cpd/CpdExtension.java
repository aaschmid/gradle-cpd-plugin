package de.aaschmid.gradle.plugins.cpd;

import org.gradle.api.plugins.quality.CodeQualityExtension;
import org.gradle.api.provider.Property;


/**
 * Configuration options for the CPD plugin.
 * <p>
 * The sample below shows various configuration options:
 *
 * <pre>
 * apply plugin: 'cpd'
 *
 * cpd {
 *     encoding = 'UTF-8'
 *     ignoreAnnotations = true
 *     language = 'java'
 *     minimumTokenCount = 20
 * }
 * </pre>
 *
 * @see CpdPlugin
 */
public abstract class CpdExtension extends CodeQualityExtension {

    /**
     * The character set encoding (e.g., UTF-8) to use when reading the source code files but also when producing the report; defaults to
     * {@code System.getProperty("file.encoding")}.
     * <p>
     * Example: {@code encoding = UTF-8}
     *
     * @return the charset encoding
     */
    public abstract Property<String> getEncoding();

    /**
     * Ignore annotations because more and more modern frameworks use annotations on classes and methods which can be very redundant and
     * causes false positives; defaults to {@code false}.
     * <p>
     * Note: if this option is recognized depends on the used {@link #getLanguage()} and its tokenizer.
     * <p>
     * Example: {@code ignoreAnnotations = true}
     *
     * @return whether annotation should be ignored
     */
    public abstract Property<Boolean> getIgnoreAnnotations();

    /**
     * Option if CPD should ignore identifiers differences, i.e. variable names, methods names, and so forth, when evaluating a duplicate
     * block; defaults to {@code false}.
     * <p>
     * Note: if this option is recognized depends on the used {@link #getLanguage()} and its tokenizer.
     * <p>
     * Example: {@code ignoreIdentifiers = true}
     *
     * @return whether identifiers should be ignored
     */
    public abstract Property<Boolean> getIgnoreIdentifiers();

    /**
     * Option if CPD should ignore literal value differences when evaluating a duplicate block; defaults to {@code false}. This means e.g.
     * that {@code foo=42;} and {@code foo=43;} will be seen as equivalent.
     * <p>
     * Note: if this option is recognized depends on the used {@link #getLanguage()} and its tokenizer.
     * <p>
     * Example: {@code ignoreLiterals = true}
     *
     * @return whether literals should be ignored
     */
    public abstract Property<Boolean> getIgnoreLiterals();

    /**
     * Flag to select the appropriate language; defaults to {@code 'java'}.
     * <p>
     * Example: {@code language = 'java'}
     *
     * @return the used language
     */
    public abstract Property<String> getLanguage();

    /**
     * A positive integer indicating the minimum token count to trigger a CPD match; defaults to {@code 50}.
     * <p>
     * Example: {@code minimumTokenCount = 25}
     *
     * @return the minimum token count
     */
    public abstract Property<Integer> getMinimumTokenCount();

    /**
     * Ignore multiple copies of files of the same name and length in comparison; defaults to {@code false}.
     * <p>
     * Example: {@code skipDuplicateFiles = true}
     *
     * @return whether duplicate files should be skipped
     */
    public abstract Property<Boolean> getSkipDuplicateFiles();

    /**
     * Whether CPD should exit with status 4 (the default behavior, true)
     * if violations are found or just with 0 (to not break the build, e.g.).
     * <p>
     * Example: {@code failOnError = false}
     *
     * @return whether CPD should fail on error
     */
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
    public abstract Property<Boolean> getFailOnViolation();

    /**
     * Enables or disables skipping of blocks configured by {@link #getSkipBlocksPattern()} like a pre-processor; defaults to {@code true}.
     * <p>
     * Example: {@code skipBlocks = false}
     *
     * @return whether blocks should be skipped by a given pattern
     * @see #getSkipBlocksPattern()
     */
    public abstract Property<Boolean> getSkipBlocks();

    /**
     * Configures the pattern, to find the blocks to skip if enabled using {@link #getSkipBlocks()}. It is a {@link String} property and
     * contains of two parts, separated by {@code '|'}. The first part is the start pattern, the second part is the ending pattern. defaults
     * to {@code '#if 0|#endif'} (which should be the same as {@link net.sourceforge.pmd.cpd.internal.CpdLanguagePropertiesDefaults#DEFAULT_SKIP_BLOCKS_PATTERN}).
     * <p>
     * Example: {@code skipBlocksPattern = '#include <|>'}
     *
     * @return the pattern used to skip blocks
     * @see #getSkipBlocks()
     */
    public abstract Property<String> getSkipBlocksPattern();
}
