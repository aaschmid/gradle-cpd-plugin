package de.aaschmid.gradle.plugins.cpd.internal;

import javax.inject.Inject;

import de.aaschmid.gradle.plugins.cpd.CpdCsvFileReport;
import org.gradle.api.Task;

public abstract class CpdCsvFileReportImpl extends CpdReportInternal implements CpdCsvFileReport {

    @Inject
    public CpdCsvFileReportImpl(String name, Task task) {
        super(name, task);
        getSeparator().convention(DEFAULT_SEPARATOR);
        getIncludeLineCount().convention(DEFAULT_INCLUDE_LINE_COUNT);
    }
}
