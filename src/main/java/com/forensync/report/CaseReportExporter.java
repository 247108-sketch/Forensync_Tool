package com.forensync.report;

import com.forensync.benchmark.PerformanceComparator.ComparisonReport;
import com.forensync.model.BenchmarkResult;
import com.forensync.model.EvidenceFileRecord;
import com.forensync.model.KeywordMatch;
import com.forensync.model.TimelineEvent;
import com.forensync.model.TriageConfig;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

/**
 * Exports ForenSync forensic triage and benchmark comparison results to Markdown, JSON, and CSV files.
 */
public final class CaseReportExporter {

    public record ExportedFiles(
            Path markdownReport,
            Path jsonReport,
            Path evidenceCsv,
            Path timelineCsv
    ) {
    }

    private CaseReportExporter() {
    }

    public static ExportedFiles exportAll(ComparisonReport report) throws IOException {
        Path outDir = report.config().outputDirectory();
        Files.createDirectories(outDir);

        Path mdPath = outDir.resolve("case-report.md");
        Path jsonPath = outDir.resolve("case-report.json");
        Path evidenceCsvPath = outDir.resolve("evidence-inventory.csv");
        Path timelineCsvPath = outDir.resolve("forensic-timeline.csv");

        Files.writeString(mdPath, buildMarkdown(report), StandardCharsets.UTF_8);
        Files.writeString(jsonPath, buildJson(report), StandardCharsets.UTF_8);
        Files.writeString(evidenceCsvPath, buildEvidenceCsv(report.baseline().records()), StandardCharsets.UTF_8);
        Files.writeString(timelineCsvPath, buildTimelineCsv(report.baseline().sortedTimeline()), StandardCharsets.UTF_8);

        return new ExportedFiles(mdPath, jsonPath, evidenceCsvPath, timelineCsvPath);
    }

    public static String buildMarkdown(ComparisonReport report) {
        TriageConfig cfg = report.config();
        BenchmarkResult baseline = report.baseline();
        StringBuilder sb = new StringBuilder(4096);

        sb.append("# ForenSync Digital Forensics Case Report\n\n");
        sb.append("- **Case ID:** `").append(cfg.caseId()).append("`\n");
        sb.append("- **Examiner:** `").append(cfg.examiner()).append("`\n");
        sb.append("- **Generated At (UTC):** `").append(Instant.now()).append("`\n");
        sb.append("- **Target Directory:** `").append(cfg.targetDirectory().toAbsolutePath().normalize()).append("`\n");
        sb.append("- **Keywords:** ").append(cfg.keywords().isEmpty() ? "_None_" : String.join(", ", cfg.keywords())).append("\n");
        sb.append("- **Worker Parallelism:** ").append(cfg.threads()).append(" thread(s) on ")
                .append(Runtime.getRuntime().availableProcessors()).append(" logical CPU core(s)\n");
        sb.append("- **Discovery Time:** ").append(String.format(Locale.US, "%.2f ms", report.discoveryDurationNanos() / 1_000_000.0))
                .append(" (").append(report.discoveredFiles()).append(" files)\n");
        sb.append("- **Result Equivalence:** ").append(report.equivalence().equivalent() ? "PASS" : "FAIL")
                .append(" — ").append(report.equivalence().summary()).append("\n\n");

        sb.append("## 1. Performance Comparison (Sequential vs. Parallel)\n\n");
        sb.append("| Execution Mode | Threads | Triage (ms) | Sort (ms) | Total (ms) | Speedup | Efficiency (%) | Throughput (MB/s) | Files/s |\n");
        sb.append("|---|---:|---:|---:|---:|---:|---:|---:|---:|\n");
        for (BenchmarkResult r : report.results()) {
            sb.append(String.format(Locale.US,
                    "| %s | %d | %.2f | %.2f | %.2f | %.2fx | %.1f%% | %.2f | %.1f |\n",
                    r.mode().getDisplayName(),
                    r.workerThreads(),
                    r.triageMillis(),
                    r.sortMillis(),
                    r.totalMillis(),
                    r.speedup(),
                    r.efficiencyPercent(),
                    r.throughputMBPerSec(),
                    r.filesPerSec()));
        }

        sb.append("\n## 2. Keyword Hit Summary\n\n");
        List<EvidenceFileRecord> hitFiles = baseline.records().stream()
                .filter(r -> r.totalKeywordHits() > 0)
                .toList();
        if (hitFiles.isEmpty()) {
            sb.append("_No keyword matches found across scanned text files._\n\n");
        } else {
            sb.append("| File | Keyword | Hits | Line Numbers | First Snippet |\n");
            sb.append("|---|---|---:|---|---|\n");
            for (EvidenceFileRecord rec : hitFiles) {
                for (KeywordMatch match : rec.keywordMatches()) {
                    sb.append("| `").append(escapeMd(rec.relativePath())).append("` | `")
                            .append(escapeMd(match.keyword())).append("` | ")
                            .append(match.hitCount()).append(" | ")
                            .append(match.lineNumbers()).append(" | ")
                            .append(escapeMd(match.firstSnippet())).append(" |\n");
                }
            }
            sb.append("\n");
        }

        sb.append("## 3. Evidence Inventory (First 100 Files)\n\n");
        sb.append("| Relative Path | Size (B) | Detected Type | SHA-256 | Modified (UTC) |\n");
        sb.append("|---|---:|---|---|---|\n");
        int limit = Math.min(100, baseline.records().size());
        for (int i = 0; i < limit; i++) {
            EvidenceFileRecord rec = baseline.records().get(i);
            sb.append("| `").append(escapeMd(rec.relativePath())).append("` | ")
                    .append(rec.sizeBytes()).append(" | ")
                    .append(rec.detectedType()).append(" | `")
                    .append(rec.sha256()).append("` | ")
                    .append(rec.modifiedAt()).append(" |\n");
        }
        if (baseline.records().size() > limit) {
            sb.append("\n_Remaining ").append(baseline.records().size() - limit)
                    .append(" files omitted from Markdown preview; see `evidence-inventory.csv` and `case-report.json`._\n");
        }

        sb.append("\n## 4. Chronological Forensic Timeline (First 100 Events)\n\n");
        sb.append("| Timestamp (UTC) | Event Type | Relative Path | Detail |\n");
        sb.append("|---|---|---|---|\n");
        int timelineLimit = Math.min(100, baseline.sortedTimeline().size());
        for (int i = 0; i < timelineLimit; i++) {
            TimelineEvent ev = baseline.sortedTimeline().get(i);
            sb.append("| ").append(ev.timestamp()).append(" | ")
                    .append(ev.eventType()).append(" | `")
                    .append(escapeMd(ev.relativePath())).append("` | ")
                    .append(escapeMd(ev.detail())).append(" |\n");
        }
        if (baseline.sortedTimeline().size() > timelineLimit) {
            sb.append("\n_Remaining ").append(baseline.sortedTimeline().size() - timelineLimit)
                    .append(" events omitted from Markdown preview; see `forensic-timeline.csv`._\n");
        }
        return sb.toString();
    }

    public static String buildJson(ComparisonReport report) {
        TriageConfig cfg = report.config();
        BenchmarkResult baseline = report.baseline();
        StringBuilder sb = new StringBuilder(8192);

        sb.append("{\n");
        sb.append("  \"caseId\": ").append(jsonString(cfg.caseId())).append(",\n");
        sb.append("  \"examiner\": ").append(jsonString(cfg.examiner())).append(",\n");
        sb.append("  \"generatedAt\": ").append(jsonString(Instant.now().toString())).append(",\n");
        sb.append("  \"targetDirectory\": ").append(jsonString(cfg.targetDirectory().toAbsolutePath().normalize().toString())).append(",\n");
        sb.append("  \"discoveredFiles\": ").append(report.discoveredFiles()).append(",\n");
        sb.append("  \"discoveryDurationMs\": ").append(fmt(report.discoveryDurationNanos() / 1_000_000.0)).append(",\n");
        sb.append("  \"equivalenceVerified\": ").append(report.equivalence().equivalent()).append(",\n");
        sb.append("  \"equivalenceSummary\": ").append(jsonString(report.equivalence().summary())).append(",\n");

        sb.append("  \"benchmarks\": [\n");
        for (int i = 0; i < report.results().size(); i++) {
            BenchmarkResult r = report.results().get(i);
            sb.append("    {\n");
            sb.append("      \"mode\": ").append(jsonString(r.mode().name())).append(",\n");
            sb.append("      \"displayName\": ").append(jsonString(r.mode().getDisplayName())).append(",\n");
            sb.append("      \"workerThreads\": ").append(r.workerThreads()).append(",\n");
            sb.append("      \"filesProcessed\": ").append(r.filesProcessed()).append(",\n");
            sb.append("      \"totalBytesProcessed\": ").append(r.totalBytesProcessed()).append(",\n");
            sb.append("      \"totalKeywordHits\": ").append(r.totalKeywordHits()).append(",\n");
            sb.append("      \"triageMs\": ").append(fmt(r.triageMillis())).append(",\n");
            sb.append("      \"sortMs\": ").append(fmt(r.sortMillis())).append(",\n");
            sb.append("      \"totalMs\": ").append(fmt(r.totalMillis())).append(",\n");
            sb.append("      \"speedup\": ").append(fmt(r.speedup())).append(",\n");
            sb.append("      \"efficiencyPercent\": ").append(fmt(r.efficiencyPercent())).append(",\n");
            sb.append("      \"throughputMBPerSec\": ").append(fmt(r.throughputMBPerSec())).append(",\n");
            sb.append("      \"filesPerSec\": ").append(fmt(r.filesPerSec())).append(",\n");
            sb.append("      \"queueWaitEvents\": ").append(r.queueWaitEvents()).append("\n");
            sb.append("    }").append(i + 1 < report.results().size() ? "," : "").append("\n");
        }
        sb.append("  ],\n");

        sb.append("  \"records\": [\n");
        List<EvidenceFileRecord> records = baseline.records();
        for (int i = 0; i < records.size(); i++) {
            EvidenceFileRecord rec = records.get(i);
            sb.append("    {\n");
            sb.append("      \"relativePath\": ").append(jsonString(rec.relativePath())).append(",\n");
            sb.append("      \"sizeBytes\": ").append(rec.sizeBytes()).append(",\n");
            sb.append("      \"sha256\": ").append(jsonString(rec.sha256())).append(",\n");
            sb.append("      \"detectedType\": ").append(jsonString(rec.detectedType())).append(",\n");
            sb.append("      \"extension\": ").append(jsonString(rec.extension())).append(",\n");
            sb.append("      \"createdAt\": ").append(jsonString(rec.createdAt().toString())).append(",\n");
            sb.append("      \"modifiedAt\": ").append(jsonString(rec.modifiedAt().toString())).append(",\n");
            sb.append("      \"accessedAt\": ").append(jsonString(rec.accessedAt().toString())).append(",\n");
            sb.append("      \"hidden\": ").append(rec.hidden()).append(",\n");
            sb.append("      \"readOnly\": ").append(rec.readOnly()).append(",\n");
            sb.append("      \"totalKeywordHits\": ").append(rec.totalKeywordHits()).append("\n");
            sb.append("    }").append(i + 1 < records.size() ? "," : "").append("\n");
        }
        sb.append("  ]\n");
        sb.append("}\n");
        return sb.toString();
    }

    public static String buildEvidenceCsv(List<EvidenceFileRecord> records) {
        StringBuilder sb = new StringBuilder(4096);
        sb.append("relative_path,size_bytes,sha256,detected_type,extension,created_at,modified_at,accessed_at,hidden,read_only,symbolic_link,keyword_hits,error\n");
        for (EvidenceFileRecord r : records) {
            sb.append(csvCell(r.relativePath())).append(',')
                    .append(r.sizeBytes()).append(',')
                    .append(csvCell(r.sha256())).append(',')
                    .append(csvCell(r.detectedType())).append(',')
                    .append(csvCell(r.extension())).append(',')
                    .append(csvCell(r.createdAt().toString())).append(',')
                    .append(csvCell(r.modifiedAt().toString())).append(',')
                    .append(csvCell(r.accessedAt().toString())).append(',')
                    .append(r.hidden()).append(',')
                    .append(r.readOnly()).append(',')
                    .append(r.symbolicLink()).append(',')
                    .append(r.totalKeywordHits()).append(',')
                    .append(csvCell(r.errorMessage() == null ? "" : r.errorMessage()))
                    .append('\n');
        }
        return sb.toString();
    }

    public static String buildTimelineCsv(List<TimelineEvent> timeline) {
        StringBuilder sb = new StringBuilder(4096);
        sb.append("timestamp,event_type,relative_path,detail\n");
        for (TimelineEvent ev : timeline) {
            sb.append(csvCell(ev.timestamp().toString())).append(',')
                    .append(csvCell(ev.eventType().name())).append(',')
                    .append(csvCell(ev.relativePath())).append(',')
                    .append(csvCell(ev.detail()))
                    .append('\n');
        }
        return sb.toString();
    }

    private static String fmt(double val) {
        return String.format(Locale.US, "%.4f", val);
    }

    private static String escapeMd(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("|", "\\|").replace("\r", " ").replace("\n", " ");
    }

    private static String csvCell(String value) {
        if (value == null) {
            return "\"\"";
        }
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    private static String jsonString(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder(value.length() + 4);
        sb.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format(Locale.US, "\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }
}
