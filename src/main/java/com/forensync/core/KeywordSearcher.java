package com.forensync.core;

import com.forensync.model.KeywordMatch;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Performs case-insensitive keyword scanning on text-compatible evidence files.
 */
public final class KeywordSearcher {

    private static final int MAX_RECORDED_LINE_NUMBERS = 25;
    private static final int MAX_SNIPPET_CHARS = 120;

    private KeywordSearcher() {
    }

    /**
     * Searches the given file for all keywords (case-insensitive).
     */
    public static List<KeywordMatch> search(Path file, List<String> keywords) throws IOException {
        if (keywords == null || keywords.isEmpty()) {
            return List.of();
        }

        List<String> normalizedKeywords = new ArrayList<>(keywords.size());
        Map<String, String> lowerToOriginal = new LinkedHashMap<>();
        for (String kw : keywords) {
            if (kw != null && !kw.isBlank()) {
                String lower = kw.toLowerCase(Locale.ROOT);
                if (!lowerToOriginal.containsKey(lower)) {
                    lowerToOriginal.put(lower, kw);
                    normalizedKeywords.add(lower);
                }
            }
        }
        if (normalizedKeywords.isEmpty()) {
            return List.of();
        }

        Map<String, Integer> hitCounts = new LinkedHashMap<>();
        Map<String, List<Integer>> lineNumbersMap = new LinkedHashMap<>();
        Map<String, String> snippetMap = new LinkedHashMap<>();
        for (String lower : normalizedKeywords) {
            hitCounts.put(lower, 0);
            lineNumbersMap.put(lower, new ArrayList<>());
        }

        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            int lineNum = 0;
            while ((line = reader.readLine()) != null) {
                lineNum++;
                String lowerLine = line.toLowerCase(Locale.ROOT);
                for (String lowerKw : normalizedKeywords) {
                    int occurrences = countOccurrences(lowerLine, lowerKw);
                    if (occurrences > 0) {
                        hitCounts.put(lowerKw, hitCounts.get(lowerKw) + occurrences);
                        List<Integer> lines = lineNumbersMap.get(lowerKw);
                        if (lines.size() < MAX_RECORDED_LINE_NUMBERS) {
                            lines.add(lineNum);
                        }
                        snippetMap.putIfAbsent(lowerKw, trimSnippet(line));
                    }
                }
            }
        } catch (MalformedInputException e) {
            // Gracefully skip files that fail strict UTF-8 decoding
            return List.of();
        }

        List<KeywordMatch> results = new ArrayList<>();
        for (String lowerKw : normalizedKeywords) {
            int count = hitCounts.get(lowerKw);
            if (count > 0) {
                results.add(new KeywordMatch(
                        lowerToOriginal.get(lowerKw),
                        count,
                        lineNumbersMap.get(lowerKw),
                        snippetMap.getOrDefault(lowerKw, "")
                ));
            }
        }
        return results;
    }

    static int countOccurrences(String haystack, String needle) {
        int count = 0;
        int idx = 0;
        while ((idx = haystack.indexOf(needle, idx)) != -1) {
            count++;
            idx += needle.length();
        }
        return count;
    }

    private static String trimSnippet(String line) {
        String trimmed = line.strip();
        if (trimmed.length() <= MAX_SNIPPET_CHARS) {
            return trimmed;
        }
        return trimmed.substring(0, MAX_SNIPPET_CHARS - 3) + "...";
    }
}
