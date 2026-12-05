package com.forensync.model;

import java.time.Instant;
import java.util.Comparator;

/**
 * Represents a chronological forensic event extracted from file metadata or content.
 */
public record TimelineEvent(
        Instant timestamp,
        EventType eventType,
        String relativePath,
        String detail
) implements Comparable<TimelineEvent> {

    public enum EventType {
        CREATED,
        MODIFIED,
        ACCESSED,
        KEYWORD_HIT
    }

    public static final Comparator<TimelineEvent> CHRONOLOGICAL_ORDER =
            Comparator.comparing(TimelineEvent::timestamp)
                    .thenComparing(TimelineEvent::eventType)
                    .thenComparing(TimelineEvent::relativePath)
                    .thenComparing(TimelineEvent::detail);

    @Override
    public int compareTo(TimelineEvent other) {
        return CHRONOLOGICAL_ORDER.compare(this, other);
    }
}
