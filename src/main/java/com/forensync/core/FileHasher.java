package com.forensync.core;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Computes streaming SHA-256 cryptographic digests for evidence files.
 */
public final class FileHasher {

    private static final int BUFFER_SIZE = 64 * 1024;
    private static final char[] HEX_ARRAY = "0123456789abcdef".toCharArray();

    private FileHasher() {
    }

    /**
     * Computes lowercase hexadecimal SHA-256 hash of the specified file.
     */
    public static String sha256(Path file) throws IOException {
        MessageDigest digest = newSha256Digest();
        byte[] buffer = new byte[BUFFER_SIZE];
        try (InputStream in = Files.newInputStream(file)) {
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }
        }
        return toHex(digest.digest());
    }

    /**
     * Computes lowercase hexadecimal SHA-256 hash of raw bytes (useful for unit tests).
     */
    public static String sha256(byte[] data) {
        MessageDigest digest = newSha256Digest();
        return toHex(digest.digest(data));
    }

    private static MessageDigest newSha256Digest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable in JVM", e);
        }
    }

    private static String toHex(byte[] bytes) {
        char[] hexChars = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xFF;
            hexChars[i * 2] = HEX_ARRAY[v >>> 4];
            hexChars[i * 2 + 1] = HEX_ARRAY[v & 0x0F];
        }
        return new String(hexChars);
    }
}
