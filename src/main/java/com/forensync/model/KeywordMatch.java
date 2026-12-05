package com.forensync.model;

import java.util.List;

/**
 * Aggregated keyword match details within a single evidence file.
 */
public record KeywordMatch(
        String keyword,
        int hitCount,
        List<Integer> lineNumbers,
        String firstSnippet
) {
    public KeywordMatch {
        lineNumbers = List.copyOf(lineNumbers);
    }
}
