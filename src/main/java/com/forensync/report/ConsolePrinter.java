package com.forensync.report;

import com.forensync.benchmark.PerformanceComparator.ComparisonReport;
import com.forensync.model.BenchmarkResult;
import com.forensync.model.EvidenceFileRecord;
import com.forensync.model.KeywordMatch;
import com.forensync.model.TimelineEvent;
import com.forensync.report.CaseReportExporter.ExportedFiles;

import java.util.List;
import java.util.Locale;

/**
 * Prints clean tabular forensic benchmark and triage summaries to stdout.
 */
public final class ConsolePrinter {

    private ConsolePrinter() {
    }

    public static void printReport(ComparisonReport report, ExportedFiles exported) {
        System.out.println("==============================================================================================");
        System.out.println("  ForenSync - Parallel Digital Forensics Evidence Triage & Performance Comparison");
        System.out.println("==============================================================================================");
        System.out.printf(Locale.US, "Case ID         : %s (Examiner: %s)%n",
                report.config().caseId(), report.config().examiner());
        System.out.printf(Locale.US, "Evidence Target : %s%n",
                report.config().targetDirectory().toAbsolutePath().normalize());
        System.out.printf(Locale.US, "Files Discovered: %d (in %.2f ms) | Threads: %d | Warmup: %s | Runs: %d%n",
                report.discoveredFiles(),
                report.discoveryDurationNanos() / 1_000_000.0,
                report.config().threads(),
                report.config().includeWarmup(),
                report.config().benchmarkRuns());
        System.out.printf(Locale.US, "Keywords        : %s%n",
                report.config().keywords().isEmpty() ? "<none>" : String.join(", ", report.config().keywords()));
        System.out.println();

        String header = String.format(Locale.US,
                "%-55s %7s %10s %9s %10s %8s %10s %10s",
                "Execution Mode", "Threads", "Triage(ms)", "Sort(ms)", "Total(ms)", "Speedup", "Eff.(%)", "MB/sec");
        String divider = "-".repeat(header.length());
        System.out.println(divider);
        System.out.println(header);
        System.out.println(divider);

        for (BenchmarkResult r : report.results()) {
            System.out.printf(Locale.US,
                    "%-55s %7d %10.2f %9.2f %10.2f %7.2fx %9.1f%% %10.2f%n",
                    r.mode().getDisplayName(),
                    r.workerThreads(),
                    r.triageMillis(),
                    r.sortMillis(),
                    r.totalMillis(),
                    r.speedup(),
                    r.efficiencyPercent(),
                    r.throughputMBPerSec());
        }
        System.out.println(divider);
        System.out.printf("Equivalence Check: [%s] %s%n%n",
                report.equivalence().equivalent() ? "PASS" : "FAIL",
                report.equivalence().summary());

        BenchmarkResult baseline = report.baseline();
        List<EvidenceFileRecord> hitRecords = baseline.records().stream()
                .filter(r -> r.totalKeywordHits() > 0)
                .toList();
        System.out.printf("Keyword Matches (%d file(s), %d total hits):%n",
                hitRecords.size(), baseline.totalKeywordHits());
        int shownHits = 0;
        for (EvidenceFileRecord rec : hitRecords) {
            if (shownHits >= 10) {
                System.out.printf("  ... (%d more matching files; see case-report.md)%n", hitRecords.size() - shownHits);
                break;
            }
            for (KeywordMatch m : rec.keywordMatches()) {
                System.out.printf("  - %-36s | %-15s | hits=%d | lines=%s%n",
                        rec.relativePath(), m.keyword(), m.hitCount(), m.lineNumbers());
            }
            shownHits++;
        }

        System.out.printf("%nTimeline Preview (%d total sorted events, showing earliest 8):%n",
                baseline.sortedTimeline().size());
        int previewCount = Math.min(8, baseline.sortedTimeline().size());
        for (int i = 0; i < previewCount; i++) {
            TimelineEvent ev = baseline.sortedTimeline().get(i);
            System.out.printf("  [%s] %-11s %-32s %s%n",
                    ev.timestamp(), ev.eventType(), ev.relativePath(), ev.detail());
        }

        if (exported != null) {
            System.out.println("\nExported Case Artifacts:");
            System.out.println("  - Markdown Report   : " + exported.markdownReport());
            System.out.println("  - JSON Report       : " + exported.jsonReport());
            System.out.println("  - Evidence CSV      : " + exported.evidenceCsv());
            System.out.println("  - Forensic Timeline : " + exported.timelineCsv());
        }
        System.out.println("==============================================================================================");
    }
}
