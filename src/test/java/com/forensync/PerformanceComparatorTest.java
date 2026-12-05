package com.forensync;

import com.forensync.TestRunner.TestCase;
import com.forensync.benchmark.PerformanceComparator;
import com.forensync.benchmark.PerformanceComparator.ComparisonReport;
import com.forensync.model.BenchmarkResult;
import com.forensync.model.ExecutionMode;
import com.forensync.model.TriageConfig;
import com.forensync.util.SampleEvidenceGenerator;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class PerformanceComparatorTest {

    @TestCase
    public void computesSpeedupEfficiencyAndThroughputAcrossAllThreeModes() throws Exception {
        Path tempRoot = Files.createTempDirectory("forensync-perf-test");
        Path evidenceDir = tempRoot.resolve("evidence");
        Path outDir = tempRoot.resolve("reports");
        try {
            SampleEvidenceGenerator.generate(evidenceDir, 30, 8);
            TriageConfig config = new TriageConfig(
                    "TEST-PERF",
                    "tester",
                    evidenceDir,
                    outDir,
                    List.of("password", "exfiltrate"),
                    4,
                    16,
                    8,
                    32,
                    1024L * 1024L,
                    2,
                    true
            );

            ComparisonReport report = new PerformanceComparator().compare(config);
            Assertions.assertEquals(3, report.results().size(), "Three execution modes benchmarked");
            Assertions.assertTrue(report.equivalence().equivalent(), "Equivalence must hold");

            BenchmarkResult seq = report.results().get(0);
            Assertions.assertEquals(ExecutionMode.SEQUENTIAL, seq.mode(), "First result is sequential");
            Assertions.assertTrue(Math.abs(seq.speedup() - 1.0) < 0.001, "Sequential speedup must be 1.0");
            Assertions.assertTrue(Math.abs(seq.efficiencyPercent() - 100.0) < 0.01, "Sequential efficiency must be 100%");

            for (BenchmarkResult r : report.results()) {
                Assertions.assertTrue(r.totalDurationNanos() > 0, "Total duration positive for " + r.mode());
                Assertions.assertTrue(r.speedup() > 0.0, "Speedup positive for " + r.mode());
                Assertions.assertTrue(r.efficiencyPercent() > 0.0, "Efficiency positive for " + r.mode());
                Assertions.assertTrue(r.throughputMBPerSec() > 0.0, "Throughput positive for " + r.mode());
            }
        } finally {
            EngineEquivalenceTest.deleteRecursively(tempRoot);
        }
    }
}
