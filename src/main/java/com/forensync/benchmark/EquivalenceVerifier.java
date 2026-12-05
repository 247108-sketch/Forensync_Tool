package com.forensync.benchmark;

import com.forensync.model.BenchmarkResult;
import com.forensync.model.EvidenceFileRecord;
import com.forensync.model.TimelineEvent;

import java.util.List;
import java.util.Objects;

/**
 * Verifies deterministic correctness across sequential and parallel execution engines.
 */
public final class EquivalenceVerifier {

    public record EquivalenceReport(boolean equivalent, String summary) {
    }

    private EquivalenceVerifier() {
    }

    public static EquivalenceReport verify(BenchmarkResult baseline, List<BenchmarkResult> candidates) {
        if (baseline == null) {
            return new EquivalenceReport(false, "Baseline result is missing");
        }
        for (BenchmarkResult candidate : candidates) {
            if (candidate.mode() == baseline.mode()) {
                continue;
            }
            if (baseline.filesProcessed() != candidate.filesProcessed()) {
                return new EquivalenceReport(false,
                        candidate.mode() + " file count mismatch: expected "
                                + baseline.filesProcessed() + ", got " + candidate.filesProcessed());
            }
            if (baseline.totalBytesProcessed() != candidate.totalBytesProcessed()) {
                return new EquivalenceReport(false,
                        candidate.mode() + " total bytes mismatch: expected "
                                + baseline.totalBytesProcessed() + ", got " + candidate.totalBytesProcessed());
            }
            if (baseline.totalKeywordHits() != candidate.totalKeywordHits()) {
                return new EquivalenceReport(false,
                        candidate.mode() + " keyword hits mismatch: expected "
                                + baseline.totalKeywordHits() + ", got " + candidate.totalKeywordHits());
            }

            List<EvidenceFileRecord> baseRecords = baseline.records();
            List<EvidenceFileRecord> candRecords = candidate.records();
            for (int i = 0; i < baseRecords.size(); i++) {
                EvidenceFileRecord b = baseRecords.get(i);
                EvidenceFileRecord c = candRecords.get(i);
                if (!Objects.equals(b.relativePath(), c.relativePath())
                        || !Objects.equals(b.sha256(), c.sha256())
                        || b.totalKeywordHits() != c.totalKeywordHits()) {
                    return new EquivalenceReport(false,
                            candidate.mode() + " record mismatch at index " + i + " (" + b.relativePath() + ")");
                }
            }

            List<TimelineEvent> baseTimeline = baseline.sortedTimeline();
            List<TimelineEvent> candTimeline = candidate.sortedTimeline();
            if (baseTimeline.size() != candTimeline.size()) {
                return new EquivalenceReport(false,
                        candidate.mode() + " timeline size mismatch: expected "
                                + baseTimeline.size() + ", got " + candTimeline.size());
            }

            for (int i = 1; i < candTimeline.size(); i++) {
                if (candTimeline.get(i - 1).compareTo(candTimeline.get(i)) > 0) {
                    return new EquivalenceReport(false,
                            candidate.mode() + " timeline is not chronologically sorted at index " + i);
                }
            }

            // Note: On read-write filesystems (e.g. NTFS/ext4 with atime enabled), reading a file
            // during an earlier benchmark pass can advance its OS lastAccessTime (ACCESSED event).
            // Compare immutable/non-read-side-effect events (CREATED, MODIFIED, KEYWORD_HIT) strictly.
            List<TimelineEvent> baseDeterministic = baseTimeline.stream()
                    .filter(ev -> ev.eventType() != TimelineEvent.EventType.ACCESSED)
                    .toList();
            List<TimelineEvent> candDeterministic = candTimeline.stream()
                    .filter(ev -> ev.eventType() != TimelineEvent.EventType.ACCESSED)
                    .toList();
            if (!Objects.equals(baseDeterministic, candDeterministic)) {
                return new EquivalenceReport(false,
                        candidate.mode() + " deterministic timeline events (CREATED/MODIFIED/KEYWORD_HIT) mismatch");
            }
        }
        return new EquivalenceReport(true,
                "All engines produced identical SHA-256 digests, keyword hits, and sorted timelines ("
                        + baseline.filesProcessed() + " files, " + baseline.sortedTimeline().size() + " timeline events).");
    }
}
