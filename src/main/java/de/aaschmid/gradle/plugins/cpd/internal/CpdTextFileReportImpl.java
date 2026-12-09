package de.aaschmid.gradle.plugins.cpd.internal;

import javax.inject.Inject;

import de.aaschmid.gradle.plugins.cpd.CpdTextFileReport;
import org.gradle.api.Task;

public abstract class CpdTextFileReportImpl extends CpdReportInternal implements CpdTextFileReport {

    @Inject
    public CpdTextFileReportImpl(String name, Task task) {
        super(name, task);
        getLineSeparator().convention(DEFAULT_LINE_SEPARATOR);
        getTrimLeadingCommonSourceWhitespaces().convention(DEFAULT_TRIM_LEADING_COMMON_SOURCE_WHITESPACE);
    }
}
