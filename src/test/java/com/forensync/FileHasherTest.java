package com.forensync;

import com.forensync.TestRunner.TestCase;
import com.forensync.core.FileHasher;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public final class FileHasherTest {

    @TestCase
    public void hashesKnownNistVectors() {
        Assertions.assertEquals(
                "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                FileHasher.sha256(new byte[0]),
                "SHA-256 of empty byte array"
        );
        Assertions.assertEquals(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                FileHasher.sha256("abc".getBytes(StandardCharsets.UTF_8)),
                "SHA-256 of 'abc'"
        );
    }

    @TestCase
    public void hashesLargeFileAcrossMultipleStreamBuffers() throws Exception {
        Path tempDir = Files.createTempDirectory("forensync-hash-test");
        try {
            byte[] payload = new byte[200 * 1024]; // > 3x 64KB buffer
            Arrays.fill(payload, (byte) 0x5A);
            Path file = tempDir.resolve("large.bin");
            Files.write(file, payload);

            String fileHash = FileHasher.sha256(file);
            String memHash = FileHasher.sha256(payload);
            Assertions.assertEquals(memHash, fileHash, "Streaming file hash should match in-memory hash");
            Assertions.assertEquals(64, fileHash.length(), "SHA-256 hex digest length must be 64");
        } finally {
            Files.deleteIfExists(tempDir.resolve("large.bin"));
            Files.deleteIfExists(tempDir);
        }
    }
}
