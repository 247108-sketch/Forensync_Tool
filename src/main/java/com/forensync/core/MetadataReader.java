package com.forensync.core;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.util.Locale;
import java.util.Set;

/**
 * Extracts filesystem metadata and performs magic-byte file type detection.
 */
public final class MetadataReader {

    private static final int HEADER_PROBE_BYTES = 512;
    private static final Set<String> TEXT_EXTENSIONS = Set.of(
            "txt", "log", "csv", "json", "xml", "yml", "yaml", "md", "ini",
            "cfg", "conf", "properties", "eml", "html", "htm", "js", "java",
            "py", "ps1", "sh", "bat", "sql"
    );

    public record FileMetadata(
            long sizeBytes,
            Instant createdAt,
            Instant modifiedAt,
            Instant accessedAt,
            boolean hidden,
            boolean readOnly,
            boolean symbolicLink,
            String extension,
            String detectedType,
            boolean textCandidate
    ) {
    }

    private MetadataReader() {
    }

    public static FileMetadata read(Path file) throws IOException {
        BasicFileAttributes attrs = Files.readAttributes(file, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        boolean hidden = false;
        try {
            hidden = Files.isHidden(file);
        } catch (IOException ignored) {
            // Non-fatal on filesystems without hidden attribute support
        }
        boolean readOnly = !Files.isWritable(file);
        String extension = extractExtension(file.getFileName() != null ? file.getFileName().toString() : "");

        byte[] header = readHeader(file);
        String detectedType = detectType(header, extension);
        boolean textCandidate = isTextCandidate(header, extension, detectedType);

        return new FileMetadata(
                attrs.size(),
                attrs.creationTime().toInstant(),
                attrs.lastModifiedTime().toInstant(),
                attrs.lastAccessTime().toInstant(),
                hidden,
                readOnly,
                attrs.isSymbolicLink(),
                extension,
                detectedType,
                textCandidate
        );
    }

    static String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot <= 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static byte[] readHeader(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buf = new byte[HEADER_PROBE_BYTES];
            int total = 0;
            while (total < buf.length) {
                int n = in.read(buf, total, buf.length - total);
                if (n <= 0) {
                    break;
                }
                total += n;
            }
            if (total == buf.length) {
                return buf;
            }
            byte[] trimmed = new byte[total];
            System.arraycopy(buf, 0, trimmed, 0, total);
            return trimmed;
        }
    }

    static String detectType(byte[] header, String extension) {
        if (startsWith(header, 0x25, 0x50, 0x44, 0x46)) {
            return "application/pdf";
        }
        if (startsWith(header, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)) {
            return "image/png";
        }
        if (startsWith(header, 0xFF, 0xD8, 0xFF)) {
            return "image/jpeg";
        }
        if (startsWith(header, 0x47, 0x49, 0x46, 0x38)) {
            return "image/gif";
        }
        if (startsWith(header, 0x50, 0x4B, 0x03, 0x04)) {
            return "application/zip";
        }
        if (startsWith(header, 0x1F, 0x8B)) {
            return "application/gzip";
        }
        if (startsWith(header, 0x7F, 0x45, 0x4C, 0x46)) {
            return "application/x-elf";
        }
        if (startsWith(header, 0x4D, 0x5A)) {
            return "application/x-dosexec";
        }
        if (startsWithAscii(header, "SQLite format 3")) {
            return "application/x-sqlite3";
        }
        if (header.length == 0) {
            return TEXT_EXTENSIONS.contains(extension) ? "text/plain" : "application/x-empty";
        }
        if (looksLikeText(header)) {
            return switch (extension) {
                case "json" -> "application/json";
                case "xml" -> "application/xml";
                case "csv" -> "text/csv";
                case "html", "htm" -> "text/html";
                case "log" -> "text/log";
                default -> "text/plain";
            };
        }
        return "application/octet-stream";
    }

    private static boolean isTextCandidate(byte[] header, String extension, String detectedType) {
        if (detectedType.startsWith("text/") || "application/json".equals(detectedType) || "application/xml".equals(detectedType)) {
            return true;
        }
        return TEXT_EXTENSIONS.contains(extension) && looksLikeText(header);
    }

    static boolean looksLikeText(byte[] bytes) {
        if (bytes.length == 0) {
            return true;
        }
        int controlCount = 0;
        for (byte b : bytes) {
            int unsigned = b & 0xFF;
            if (unsigned == 0) {
                return false;
            }
            if (unsigned < 0x20 && unsigned != '\n' && unsigned != '\r' && unsigned != '\t' && unsigned != '\f') {
                controlCount++;
            }
        }
        return (controlCount * 100) <= (bytes.length * 5);
    }

    private static boolean startsWith(byte[] data, int... magic) {
        if (data.length < magic.length) {
            return false;
        }
        for (int i = 0; i < magic.length; i++) {
            if ((data[i] & 0xFF) != magic[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean startsWithAscii(byte[] data, String prefix) {
        if (data.length < prefix.length()) {
            return false;
        }
        for (int i = 0; i < prefix.length(); i++) {
            if (data[i] != (byte) prefix.charAt(i)) {
                return false;
            }
        }
        return true;
    }
}
