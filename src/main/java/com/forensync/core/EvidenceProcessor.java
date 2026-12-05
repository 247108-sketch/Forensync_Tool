package com.forensync.core;

import com.forensync.model.EvidenceFileRecord;
import com.forensync.model.KeywordMatch;
import com.forensync.model.TimelineEvent;
import com.forensync.model.TimelineEvent.EventType;
import com.forensync.model.TriageConfig;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Executes single-file forensic triage: hashing, metadata extraction, keyword scanning,
 * and timeline event generation.
 */
public final class EvidenceProcessor {

    public record ProcessedEvidence(
            EvidenceFileRecord record,
            List<TimelineEvent> events
    ) {
    }

    private EvidenceProcessor() {
    }

    public static ProcessedEvidence process(Path file, Path rootDir, TriageConfig config) {
        String relativePath = toUnixRelativePath(rootDir, file);
        try {
            MetadataReader.FileMetadata meta = MetadataReader.read(file);
            String sha256 = FileHasher.sha256(file);

            List<KeywordMatch> matches = List.of();
            if (meta.textCandidate()
                    && meta.sizeBytes() <= config.maxSearchFileBytes()
                    && !config.keywords().isEmpty()) {
                matches = KeywordSearcher.search(file, config.keywords());
            }

            EvidenceFileRecord record = new EvidenceFileRecord(
                    relativePath,
                    meta.sizeBytes(),
                    sha256,
                    meta.detectedType(),
                    meta.extension(),
                    meta.createdAt(),
                    meta.modifiedAt(),
                    meta.accessedAt(),
                    meta.hidden(),
                    meta.readOnly(),
                    meta.symbolicLink(),
                    matches,
                    null
            );

            List<TimelineEvent> events = buildTimelineEvents(record);
            return new ProcessedEvidence(record, events);
        } catch (Exception e) {
            EvidenceFileRecord errorRecord = new EvidenceFileRecord(
                    relativePath,
                    0L,
                    "",
                    "unknown",
                    MetadataReader.extractExtension(file.getFileName() != null ? file.getFileName().toString() : ""),
                    Instant.EPOCH,
                    Instant.EPOCH,
                    Instant.EPOCH,
                    false,
                    false,
                    false,
                    List.of(),
                    e.getClass().getSimpleName() + ": " + e.getMessage()
            );
            return new ProcessedEvidence(errorRecord, List.of());
        }
    }

    private static List<TimelineEvent> buildTimelineEvents(EvidenceFileRecord record) {
        List<TimelineEvent> events = new ArrayList<>(4);
        events.add(new TimelineEvent(
                record.createdAt(),
                EventType.CREATED,
                record.relativePath(),
                "File created (" + record.detectedType() + ", " + record.sizeBytes() + " bytes)"
        ));
        events.add(new TimelineEvent(
                record.modifiedAt(),
                EventType.MODIFIED,
                record.relativePath(),
                "File modified (SHA-256: " + abbreviateHash(record.sha256()) + ")"
        ));
        events.add(new TimelineEvent(
                record.accessedAt(),
                EventType.ACCESSED,
                record.relativePath(),
                "File last accessed"
        ));
        for (KeywordMatch match : record.keywordMatches()) {
            events.add(new TimelineEvent(
                    record.modifiedAt(),
                    EventType.KEYWORD_HIT,
                    record.relativePath(),
                    "Keyword '" + match.keyword() + "' matched " + match.hitCount() + " time(s) at lines " + match.lineNumbers()
            ));
        }
        return events;
    }

    private static String abbreviateHash(String sha256) {
        if (sha256 == null || sha256.length() < 12) {
            return String.valueOf(sha256);
        }
        return sha256.substring(0, 12) + "...";
    }

    public static String toUnixRelativePath(Path rootDir, Path file) {
        Path normalizedRoot = rootDir.toAbsolutePath().normalize();
        Path normalizedFile = file.toAbsolutePath().normalize();
        if (normalizedFile.startsWith(normalizedRoot)) {
            return normalizedRoot.relativize(normalizedFile).toString().replace('\\', '/');
        }
        return normalizedFile.toString().replace('\\', '/');
    }
}
