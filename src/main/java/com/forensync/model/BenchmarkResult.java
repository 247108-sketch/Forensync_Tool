package com.forensync.model;

import java.util.List;

/**
 * Captures execution metrics, performance ratios, and triaged output for one engine run.
 */
public record BenchmarkResult(
        ExecutionMode mode,
        int workerThreads,
        int filesProcessed,
        long totalBytesProcessed,
        int totalKeywordHits,
        long triageDurationNanos,
        long sortDurationNanos,
        long totalDurationNanos,
        double speedup,
        double efficiencyPercent,
        double throughputMBPerSec,
        double filesPerSec,
        long queueWaitEvents,
        List<EvidenceFileRecord> records,
        List<TimelineEvent> sortedTimeline
) {
    public BenchmarkResult {
        records = List.copyOf(records);
        sortedTimeline = List.copyOf(sortedTimeline);
    }

    public double triageMillis() {
        return triageDurationNanos / 1_000_000.0;
    }

    public double sortMillis() {
        return sortDurationNanos / 1_000_000.0;
    }

    public double totalMillis() {
        return totalDurationNanos / 1_000_000.0;
    }

    public BenchmarkResult withRelativeMetrics(long sequentialTotalNanos) {
        double computedSpeedup = totalDurationNanos > 0
                ? (double) sequentialTotalNanos / (double) totalDurationNanos
                : 1.0;
        double computedEfficiency = workerThreads > 0
                ? (computedSpeedup / workerThreads) * 100.0
                : 100.0;
        return new BenchmarkResult(
                mode,
                workerThreads,
                filesProcessed,
                totalBytesProcessed,
                totalKeywordHits,
                triageDurationNanos,
                sortDurationNanos,
                totalDurationNanos,
                computedSpeedup,
                computedEfficiency,
                throughputMBPerSec,
                filesPerSec,
                queueWaitEvents,
                records,
                sortedTimeline
        );
    }
}
