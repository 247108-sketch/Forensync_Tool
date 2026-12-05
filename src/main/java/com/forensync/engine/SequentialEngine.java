package com.forensync.engine;

import com.forensync.core.EvidenceProcessor;
import com.forensync.core.EvidenceProcessor.ProcessedEvidence;
import com.forensync.model.BenchmarkResult;
import com.forensync.model.EvidenceFileRecord;
import com.forensync.model.ExecutionMode;
import com.forensync.model.TimelineEvent;
import com.forensync.model.TriageConfig;
import com.forensync.sort.SequentialMergeSort;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Single-threaded baseline engine performing sequential file triage and Sequential Merge Sort.
 */
public final class SequentialEngine implements TriageEngine {

    @Override
    public ExecutionMode mode() {
        return ExecutionMode.SEQUENTIAL;
    }

    @Override
    public BenchmarkResult execute(List<Path> files, TriageConfig config) {
        long startTotal = System.nanoTime();

        Path root = config.targetDirectory().toAbsolutePath().normalize();
        List<EvidenceFileRecord> records = new ArrayList<>(files.size());
        List<TimelineEvent> rawEvents = new ArrayList<>(files.size() * 3);
        long totalBytes = 0L;
        int totalKeywordHits = 0;

        long startTriage = System.nanoTime();
        for (Path file : files) {
            ProcessedEvidence processed = EvidenceProcessor.process(file, root, config);
            EvidenceFileRecord record = processed.record();
            records.add(record);
            rawEvents.addAll(processed.events());
            totalBytes += record.sizeBytes();
            totalKeywordHits += record.totalKeywordHits();
        }
        records.sort(Comparator.comparing(EvidenceFileRecord::relativePath));
        long triageNanos = System.nanoTime() - startTriage;

        long startSort = System.nanoTime();
        List<TimelineEvent> sortedTimeline = SequentialMergeSort.sort(rawEvents.toArray(new TimelineEvent[0]));
        long sortNanos = System.nanoTime() - startSort;

        long totalNanos = System.nanoTime() - startTotal;

        return new BenchmarkResult(
                ExecutionMode.SEQUENTIAL,
                1,
                records.size(),
                totalBytes,
                totalKeywordHits,
                triageNanos,
                sortNanos,
                totalNanos,
                1.0,
                100.0,
                TriageEngine.computeThroughputMBPerSec(totalBytes, totalNanos),
                TriageEngine.computeFilesPerSec(records.size(), totalNanos),
                0L,
                records,
                sortedTimeline
        );
    }
}
