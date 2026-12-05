package com.forensync;

import com.forensync.TestRunner.TestCase;
import com.forensync.benchmark.PerformanceComparator;
import com.forensync.benchmark.PerformanceComparator.ComparisonReport;
import com.forensync.model.TriageConfig;
import com.forensync.report.CaseReportExporter;
import com.forensync.report.CaseReportExporter.ExportedFiles;
import com.forensync.util.SampleEvidenceGenerator;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class ReportExporterTest {

    @TestCase
    public void exportsMarkdownJsonAndCsvCaseReports() throws Exception {
        Path tempRoot = Files.createTempDirectory("forensync-report-test");
        Path evidenceDir = tempRoot.resolve("evidence");
        Path outDir = tempRoot.resolve("reports");
        try {
            SampleEvidenceGenerator.generate(evidenceDir, 12, 4);
            TriageConfig config = new TriageConfig(
                    "CASE-EXPORT-01",
                    "analyst",
                    evidenceDir,
                    outDir,
                    List.of("password", "ransom"),
                    2,
                    8,
                    4,
                    16,
                    1024L * 1024L,
                    1,
                    false
            );

            ComparisonReport report = new PerformanceComparator().compare(config);
            ExportedFiles exported = CaseReportExporter.exportAll(report);

            Assertions.assertTrue(Files.exists(exported.markdownReport()), "Markdown report created");
            Assertions.assertTrue(Files.exists(exported.jsonReport()), "JSON report created");
            Assertions.assertTrue(Files.exists(exported.evidenceCsv()), "Evidence CSV created");
            Assertions.assertTrue(Files.exists(exported.timelineCsv()), "Timeline CSV created");

            String md = Files.readString(exported.markdownReport());
            Assertions.assertTrue(md.contains("CASE-EXPORT-01"), "Markdown contains Case ID");
            Assertions.assertTrue(md.contains("Performance Comparison"), "Markdown contains performance section");

            String json = Files.readString(exported.jsonReport());
            Assertions.assertTrue(json.contains("\"equivalenceVerified\": true"), "JSON confirms equivalence");

            String csv = Files.readString(exported.evidenceCsv());
            Assertions.assertTrue(csv.startsWith("relative_path,size_bytes,sha256"), "CSV header intact");
        } finally {
            EngineEquivalenceTest.deleteRecursively(tempRoot);
        }
    }
}
