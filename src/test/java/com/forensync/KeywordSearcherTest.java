package com.forensync;

import com.forensync.TestRunner.TestCase;
import com.forensync.core.KeywordSearcher;
import com.forensync.model.KeywordMatch;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class KeywordSearcherTest {

    @TestCase
    public void findsCaseInsensitiveMultipleHitsAndLineNumbers() throws Exception {
        Path tempDir = Files.createTempDirectory("forensync-kw-test");
        Path file = tempDir.resolve("audit.log");
        try {
            Files.writeString(file, """
                    line 1 normal entry
                    line 2 Password reset requested; PASSWORD policy check
                    line 3 confidential transfer initiated
                    line 4 another CONFIDENTIAL note
                    """);

            List<KeywordMatch> matches = KeywordSearcher.search(file, List.of("password", "confidential", "ransom"));
            Assertions.assertEquals(2, matches.size(), "Two keywords matched");

            KeywordMatch pw = matches.get(0);
            Assertions.assertEquals("password", pw.keyword(), "Keyword label");
            Assertions.assertEquals(2, pw.hitCount(), "Password hit count across same line");
            Assertions.assertEquals(List.of(2), pw.lineNumbers(), "Password line numbers");

            KeywordMatch conf = matches.get(1);
            Assertions.assertEquals("confidential", conf.keyword(), "Second keyword label");
            Assertions.assertEquals(2, conf.hitCount(), "Confidential hit count");
            Assertions.assertEquals(List.of(3, 4), conf.lineNumbers(), "Confidential line numbers");
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(tempDir);
        }
    }
}
