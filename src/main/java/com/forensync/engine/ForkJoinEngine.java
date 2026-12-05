package com.forensync.engine;

import com.forensync.core.EvidenceProcessor;
import com.forensync.core.EvidenceProcessor.ProcessedEvidence;
import com.forensync.model.BenchmarkResult;
import com.forensync.model.EvidenceFileRecord;
import com.forensync.model.ExecutionMode;
import com.forensync.model.TimelineEvent;
import com.forensync.model.TriageConfig;
import com.forensync.sort.ParallelMergeSort;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;

/**
 * Parallel engine using {@link ForkJoinPool} work-stealing {@link RecursiveTask} divide-and-conquer
 * for evidence triage and {@link ParallelMergeSort} for chronological timeline ordering.
 */
public final class ForkJoinEngine implements TriageEngine {

    @Override
    public ExecutionMode mode() {
        return ExecutionMode.FORK_JOIN;
    }

    @Override
    public BenchmarkResult execute(List<Path> files, TriageConfig config) {
        long startTotal = System.nanoTime();

        int parallelism = config.threads();
        Path root = config.targetDirectory().toAbsolutePath().normalize();

        PartialResult aggregated;
        List<EvidenceFileRecord> records;
        List<TimelineEvent> sortedTimeline;
        long triageNanos;
        long sortNanos;

        try (ForkJoinPool pool = new ForkJoinPool(parallelism)) {
            long startTriage = System.nanoTime();
            if (files.isEmpty()) {
                aggregated = PartialResult.EMPTY;
            } else {
                aggregated = pool.invoke(new TriageTask(files, 0, files.size(), root, config));
            }
            records = new ArrayList<>(aggregated.records);
            records.sort(Comparator.comparing(EvidenceFileRecord::relativePath));
            triageNanos = System.nanoTime() - startTriage;

            long startSort = System.nanoTime();
            sortedTimeline = ParallelMergeSort.sortWithPool(
                    aggregated.events.toArray(new TimelineEvent[0]),
                    pool,
                    config.parallelSortThreshold()
            );
            sortNanos = System.nanoTime() - startSort;
        }

        long totalNanos = System.nanoTime() - startTotal;

        return new BenchmarkResult(
                ExecutionMode.FORK_JOIN,
                parallelism,
                records.size(),
                aggregated.totalBytes,
                aggregated.totalKeywordHits,
                triageNanos,
                sortNanos,
                totalNanos,
                1.0,
                100.0,
                TriageEngine.computeThroughputMBPerSec(aggregated.totalBytes, totalNanos),
                TriageEngine.computeFilesPerSec(records.size(), totalNanos),
                0L,
                records,
                sortedTimeline
        );
    }

    private record PartialResult(
            List<EvidenceFileRecord> records,
            List<TimelineEvent> events,
            long totalBytes,
            int totalKeywordHits
    ) {
        static final PartialResult EMPTY = new PartialResult(List.of(), List.of(), 0L, 0);

        static PartialResult merge(PartialResult left, PartialResult right) {
            List<EvidenceFileRecord> mergedRecords = new ArrayList<>(left.records.size() + right.records.size());
            mergedRecords.addAll(left.records);
            mergedRecords.addAll(right.records);

            List<TimelineEvent> mergedEvents = new ArrayList<>(left.events.size() + right.events.size());
            mergedEvents.addAll(left.events);
            mergedEvents.addAll(right.events);

            return new PartialResult(
                    mergedRecords,
                    mergedEvents,
                    left.totalBytes + right.totalBytes,
                    left.totalKeywordHits + right.totalKeywordHits
            );
        }
    }

    private static final class TriageTask extends RecursiveTask<PartialResult> {
        private final List<Path> files;
        private final int start;
        private final int end;
        private final Path root;
        private final TriageConfig config;

        private TriageTask(List<Path> files, int start, int end, Path root, TriageConfig config) {
            this.files = files;
            this.start = start;
            this.end = end;
            this.root = root;
            this.config = config;
        }

        @Override
        protected PartialResult compute() {
            int count = end - start;
            if (count <= config.forkJoinThreshold()) {
                List<EvidenceFileRecord> records = new ArrayList<>(count);
                List<TimelineEvent> events = new ArrayList<>(count * 3);
                long bytes = 0L;
                int hits = 0;

                for (int i = start; i < end; i++) {
                    ProcessedEvidence processed = EvidenceProcessor.process(files.get(i), root, config);
                    EvidenceFileRecord record = processed.record();
                    records.add(record);
                    events.addAll(processed.events());
                    bytes += record.sizeBytes();
                    hits += record.totalKeywordHits();
                }
                return new PartialResult(records, events, bytes, hits);
            }

            int mid = start + count / 2;
            TriageTask leftTask = new TriageTask(files, start, mid, root, config);
            TriageTask rightTask = new TriageTask(files, mid, end, root, config);
            leftTask.fork();
            PartialResult rightResult = rightTask.compute();
            PartialResult leftResult = leftTask.join();
            return PartialResult.merge(leftResult, rightResult);
        }
    }
}
