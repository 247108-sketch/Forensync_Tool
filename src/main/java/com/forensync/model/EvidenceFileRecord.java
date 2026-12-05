package com.forensync.model;

import java.time.Instant;
import java.util.List;

/**
 * Forensic triage record for a single discovered evidence file.
 */
public record EvidenceFileRecord(
        String relativePath,
        long sizeBytes,
        String sha256,
        String detectedType,
        String extension,
        Instant createdAt,
        Instant modifiedAt,
        Instant accessedAt,
        boolean hidden,
        boolean readOnly,
        boolean symbolicLink,
        List<KeywordMatch> keywordMatches,
        String errorMessage
) {
    public EvidenceFileRecord {
        keywordMatches = List.copyOf(keywordMatches);
    }

    public boolean hasError() {
        return errorMessage != null && !errorMessage.isBlank();
    }

    public int totalKeywordHits() {
        int total = 0;
        for (KeywordMatch match : keywordMatches) {
            total += match.hitCount();
        }
        return total;
    }
}
