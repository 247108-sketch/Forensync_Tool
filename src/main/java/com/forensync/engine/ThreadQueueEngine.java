package com.forensync.engine;

import com.forensync.concurrency.EvidenceTask;
import com.forensync.concurrency.EvidenceTaskQueue;
import com.forensync.concurrency.SynchronizedResultCollector;
import com.forensync.core.EvidenceProcessor;
import com.forensync.core.EvidenceProcessor.ProcessedEvidence;
import com.forensync.model.BenchmarkResult;
import com.forensync.model.EvidenceFileRecord;
import com.forensync.model.ExecutionMode;
import com.forensync.model.TimelineEvent;
import com.forensync.model.TriageConfig;
import com.forensync.sort.ParallelMergeSort;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Parallel engine using explicit Java {@link Thread}s, a custom bounded synchronized
 * {@link EvidenceTaskQueue} ({@code wait/notifyAll}), a {@link SynchronizedResultCollector},
 * and {@link ParallelMergeSort}.
 */
public final class ThreadQueueEngine implements TriageEngine {

    @Override
    public ExecutionMode mode() {
        return ExecutionMode.THREAD_QUEUE;
    }

    @Override
    public BenchmarkResult execute(List<Path> files, TriageConfig config) {
        long startTotal = System.nanoTime();

        int workerCount = config.threads();
        Path root = config.targetDirectory().toAbsolutePath().normalize();
        EvidenceTaskQueue queue = new EvidenceTaskQueue(config.queueCapacity());
        SynchronizedResultCollector collector = new SynchronizedResultCollector(files.size());
        AtomicReference<Throwable> workerFailure = new AtomicReference<>();

        long startTriage = System.nanoTime();

        Thread producer = new Thread(() -> {
            try {
                for (int i = 0; i < files.size(); i++) {
                    queue.enqueue(new EvidenceTask(i, files.get(i)));
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                workerFailure.compareAndSet(null, e);
            } finally {
                queue.close();
            }
        }, "forensync-producer");

        Thread[] workers = new Thread[workerCount];
        for (int i = 0; i < workerCount; i++) {
            workers[i] = new Thread(() -> {
                try {
                    EvidenceTask task;
                    while ((task = queue.dequeue()) != null) {
                        ProcessedEvidence processed = EvidenceProcessor.process(task.file(), root, config);
                        collector.add(processed);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    workerFailure.compareAndSet(null, e);
                } catch (Throwable t) {
                    workerFailure.compareAndSet(null, t);
                }
            }, "forensync-worker-" + (i + 1));
        }

        producer.start();
        for (Thread worker : workers) {
            worker.start();
        }

        try {
            producer.join();
            for (Thread worker : workers) {
                worker.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("ThreadQueueEngine interrupted while waiting for workers", e);
        }

        if (workerFailure.get() != null) {
            throw new IllegalStateException("Worker execution failed", workerFailure.get());
        }

        List<EvidenceFileRecord> records = collector.getSortedRecords();
        TimelineEvent[] timelineArray = collector.getTimelineArray();
        long triageNanos = System.nanoTime() - startTriage;

        long startSort = System.nanoTime();
        List<TimelineEvent> sortedTimeline = ParallelMergeSort.sort(
                timelineArray,
                workerCount,
                config.parallelSortThreshold()
        );
        long sortNanos = System.nanoTime() - startSort;

        long totalNanos = System.nanoTime() - startTotal;
        long totalBytes = collector.getTotalBytesProcessed();

        return new BenchmarkResult(
                ExecutionMode.THREAD_QUEUE,
                workerCount,
                records.size(),
                totalBytes,
                collector.getTotalKeywordHits(),
                triageNanos,
                sortNanos,
                totalNanos,
                1.0,
                100.0,
                TriageEngine.computeThroughputMBPerSec(totalBytes, totalNanos),
                TriageEngine.computeFilesPerSec(records.size(), totalNanos),
                queue.getWaitEvents(),
                records,
                sortedTimeline
        );
    }
}
