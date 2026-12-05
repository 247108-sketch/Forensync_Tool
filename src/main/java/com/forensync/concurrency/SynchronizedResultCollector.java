package com.forensync.concurrency;

import com.forensync.core.EvidenceProcessor.ProcessedEvidence;
import com.forensync.model.EvidenceFileRecord;
import com.forensync.model.TimelineEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Thread-safe synchronized aggregator for forensic triage results produced by worker threads.
 */
public final class SynchronizedResultCollector {

    private final List<EvidenceFileRecord> records;
    private final List<TimelineEvent> timelineEvents;
    private long totalBytesProcessed = 0L;
    private int totalKeywordHits = 0;

    public SynchronizedResultCollector(int expectedFiles) {
        int capacity = Math.max(16, expectedFiles);
        this.records = new ArrayList<>(capacity);
        this.timelineEvents = new ArrayList<>(capacity * 3);
    }

    public synchronized void add(ProcessedEvidence processed) {
        EvidenceFileRecord record = processed.record();
        records.add(record);
        timelineEvents.addAll(processed.events());
        totalBytesProcessed += record.sizeBytes();
        totalKeywordHits += record.totalKeywordHits();
    }

    public synchronized List<EvidenceFileRecord> getSortedRecords() {
        List<EvidenceFileRecord> copy = new ArrayList<>(records);
        copy.sort(Comparator.comparing(EvidenceFileRecord::relativePath));
        return copy;
    }

    public synchronized TimelineEvent[] getTimelineArray() {
        return timelineEvents.toArray(new TimelineEvent[0]);
    }

    public synchronized int getFilesProcessed() {
        return records.size();
    }

    public synchronized long getTotalBytesProcessed() {
        return totalBytesProcessed;
    }

    public synchronized int getTotalKeywordHits() {
        return totalKeywordHits;
    }
}
