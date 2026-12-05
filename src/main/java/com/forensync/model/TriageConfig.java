package com.forensync.model;

import java.nio.file.Path;
import java.util.List;

/**
 * Configuration parameters controlling forensic triage and benchmarking runs.
 */
public record TriageConfig(
        String caseId,
        String examiner,
        Path targetDirectory,
        Path outputDirectory,
        List<String> keywords,
        int threads,
        int queueCapacity,
        int forkJoinThreshold,
        int parallelSortThreshold,
        long maxSearchFileBytes,
        int benchmarkRuns,
        boolean includeWarmup
) {
    public TriageConfig {
        keywords = List.copyOf(keywords);
        if (threads < 1) {
            throw new IllegalArgumentException("threads must be >= 1");
        }
        if (queueCapacity < 1) {
            throw new IllegalArgumentException("queueCapacity must be >= 1");
        }
        if (forkJoinThreshold < 1) {
            throw new IllegalArgumentException("forkJoinThreshold must be >= 1");
        }
        if (parallelSortThreshold < 2) {
            throw new IllegalArgumentException("parallelSortThreshold must be >= 2");
        }
        if (benchmarkRuns < 1) {
            throw new IllegalArgumentException("benchmarkRuns must be >= 1");
        }
    }

    public static TriageConfig defaults(Path targetDirectory, Path outputDirectory, List<String> keywords) {
        int cores = Math.max(2, Runtime.getRuntime().availableProcessors());
        return new TriageConfig(
                "CASE-" + java.time.LocalDate.now(),
                System.getProperty("user.name", "examiner"),
                targetDirectory,
                outputDirectory,
                keywords,
                cores,
                256,
                16,
                256,
                10L * 1024L * 1024L,
                1,
                true
        );
    }
}
