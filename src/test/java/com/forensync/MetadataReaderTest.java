package com.forensync;

import com.forensync.TestRunner.TestCase;
import com.forensync.core.MetadataReader;
import com.forensync.core.MetadataReader.FileMetadata;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class MetadataReaderTest {

    @TestCase
    public void detectsPngAndPdfMagicBytes() throws Exception {
        Path tempDir = Files.createTempDirectory("forensync-meta-test");
        Path png = tempDir.resolve("image.dat");
        Path pdf = tempDir.resolve("doc.pdf");
        Path log = tempDir.resolve("system.log");
        try {
            Files.write(png, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00});
            Files.write(pdf, "%PDF-1.7\n%...".getBytes(StandardCharsets.US_ASCII));
            Files.writeString(log, "2026-12-05 INFO startup complete\n");

            FileMetadata pngMeta = MetadataReader.read(png);
            Assertions.assertEquals("image/png", pngMeta.detectedType(), "PNG magic header detection");
            Assertions.assertFalse(pngMeta.textCandidate(), "PNG must not be treated as text");
            Assertions.assertEquals(9L, pngMeta.sizeBytes(), "PNG size");

            FileMetadata pdfMeta = MetadataReader.read(pdf);
            Assertions.assertEquals("application/pdf", pdfMeta.detectedType(), "PDF magic header detection");
            Assertions.assertEquals("pdf", pdfMeta.extension(), "PDF extension");

            FileMetadata logMeta = MetadataReader.read(log);
            Assertions.assertEquals("text/log", logMeta.detectedType(), "Log file detection");
            Assertions.assertTrue(logMeta.textCandidate(), "Log file should be text candidate");
            Assertions.assertNotNull(logMeta.createdAt(), "Created timestamp present");
            Assertions.assertNotNull(logMeta.modifiedAt(), "Modified timestamp present");
        } finally {
            Files.deleteIfExists(png);
            Files.deleteIfExists(pdf);
            Files.deleteIfExists(log);
            Files.deleteIfExists(tempDir);
        }
    }
}
