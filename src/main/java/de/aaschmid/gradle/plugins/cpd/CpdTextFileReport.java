package de.aaschmid.gradle.plugins.cpd;

import org.gradle.api.provider.Property;
import org.gradle.api.reporting.SingleFileReport;
import org.gradle.api.tasks.Input;

/**
 * The single file simple text report for code/paste (= duplication) detection.
 *
 * @see CpdPlugin
 */
public interface CpdTextFileReport extends SingleFileReport {

    /** Default line separator */
    String DEFAULT_LINE_SEPARATOR = "=====================================================================";

    /** Default setting if the leading common whitespace of a source code snipped should be trimmed or not. */
    boolean DEFAULT_TRIM_LEADING_COMMON_SOURCE_WHITESPACE = false;

    /**
     * @return if the common leading whitespace of a source code snippet should be trimmed (= {@code true}) or not (= {@code false});
     * defaults to {@link #DEFAULT_TRIM_LEADING_COMMON_SOURCE_WHITESPACE}.
     */
    @Input
    Property<Boolean> getTrimLeadingCommonSourceWhitespaces();

    /**
     * @return the line separator {@link String} used to generate text report; defaults to {@link #DEFAULT_LINE_SEPARATOR}.
     */
    @Input
    Property<String> getLineSeparator();
}
