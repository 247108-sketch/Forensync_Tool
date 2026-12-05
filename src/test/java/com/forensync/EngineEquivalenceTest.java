package com.forensync;

import com.forensync.TestRunner.TestCase;
import com.forensync.benchmark.EquivalenceVerifier;
import com.forensync.benchmark.EquivalenceVerifier.EquivalenceReport;
import com.forensync.core.FileDiscovery;
import com.forensync.engine.ForkJoinEngine;
import com.forensync.engine.SequentialEngine;
import com.forensync.engine.ThreadQueueEngine;
import com.forensync.model.BenchmarkResult;
import com.forensync.model.TriageConfig;
import com.forensync.util.SampleEvidenceGenerator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

public final class EngineEquivalenceTest {

    @TestCase
    public void sequentialThreadsAndForkJoinProduceIdenticalForensicOutputs() throws Exception {
        Path tempRoot = Files.createTempDirectory("forensync-equiv-test");
        Path evidenceDir = tempRoot.resolve("evidence");
        Path outDir = tempRoot.resolve("reports");
        try {
            SampleEvidenceGenerator.generate(evidenceDir, 45, 8);
            TriageConfig config = new TriageConfig(
                    "TEST-EQUIV",
                    "tester",
                    evidenceDir,
                    outDir,
                    List.of("password", "confidential", "bitcoin"),
                    4,
                    8,
                    8,
                    32,
                    1024L * 1024L,
                    1,
                    false
            );

            List<Path> files = FileDiscovery.discoverFiles(evidenceDir);
            Assertions.assertEquals(45, files.size(), "Discovered file count");

            BenchmarkResult seq = new SequentialEngine().execute(files, config);
            BenchmarkResult tq = new ThreadQueueEngine().execute(files, config);
            BenchmarkResult fj = new ForkJoinEngine().execute(files, config);

            EquivalenceReport report = EquivalenceVerifier.verify(seq, List.of(seq, tq, fj));
            Assertions.assertTrue(report.equivalent(), report.summary());
            Assertions.assertTrue(seq.totalKeywordHits() > 0, "Sample dataset must yield keyword hits");
        } finally {
            deleteRecursively(tempRoot);
        }
    }

    static void deleteRecursively(Path root) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        try (var stream = Files.walk(root)) {
            stream.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
        }
    }
}
