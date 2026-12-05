package com.forensync.engine;

import com.forensync.model.BenchmarkResult;
import com.forensync.model.ExecutionMode;
import com.forensync.model.TriageConfig;

import java.nio.file.Path;
import java.util.List;

/**
 * Strategy interface for sequential and parallel forensic triage engines.
 */
public interface TriageEngine {

    ExecutionMode mode();

    BenchmarkResult execute(List<Path> files, TriageConfig config);

    static double computeThroughputMBPerSec(long bytes, long totalNanos) {
        if (totalNanos <= 0) {
            return 0.0;
        }
        double megabytes = bytes / (1024.0 * 1024.0);
        double seconds = totalNanos / 1_000_000_000.0;
        return megabytes / seconds;
    }

    static double computeFilesPerSec(int files, long totalNanos) {
        if (totalNanos <= 0) {
            return 0.0;
        }
        double seconds = totalNanos / 1_000_000_000.0;
        return files / seconds;
    }
}
