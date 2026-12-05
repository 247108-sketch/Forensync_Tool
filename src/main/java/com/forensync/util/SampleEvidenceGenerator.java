package com.forensync.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Random;

/**
 * Generates a deterministic synthetic digital evidence directory containing nested logs,
 * emails, configuration files, and simulated binary artifacts with realistic timestamps
 * and planted forensic keywords for safe benchmarking and demonstration.
 */
public final class SampleEvidenceGenerator {

    private static final String[] FOLDERS = {
            "logs/auth",
            "logs/network",
            "users/alice/Documents",
            "users/alice/Downloads",
            "users/bob/Mail",
            "system/temp"
    };

    private static final String[] SUSPICIOUS_LINES = {
            "ALERT: Repeated failed password attempts from external IP 198.51.100.42",
            "NOTE: Staging archive for exfiltrate_drop_09.zip marked confidential",
            "TRANSFER: Wallet address bc1qexample998877 received 0.42 bitcoin settlement",
            "INCIDENT: Possible ransom note artifact detected in temp directory",
            "AUDIT: Admin token rotated after unauthorized credential export"
    };

    private SampleEvidenceGenerator() {
    }

    public static void generate(Path targetDir, int fileCount, int approxKbPerFile) throws IOException {
        Files.createDirectories(targetDir);
        Random rng = new Random(20261205L);
        Instant baseTime = Instant.parse("2026-11-15T08:00:00Z");

        for (String folder : FOLDERS) {
            Files.createDirectories(targetDir.resolve(folder));
        }

        int targetBytes = Math.max(512, approxKbPerFile * 1024);
        for (int i = 0; i < fileCount; i++) {
            String folder = FOLDERS[i % FOLDERS.length];
            boolean isBinary = (i % 5 == 4);
            Path filePath;
            if (isBinary) {
                filePath = targetDir.resolve(folder).resolve(String.format("artifact_%04d.bin", i));
                writeBinaryArtifact(filePath, targetBytes, i, rng);
            } else {
                String ext = switch (i % 4) {
                    case 0 -> ".log";
                    case 1 -> ".txt";
                    case 2 -> ".json";
                    default -> ".csv";
                };
                filePath = targetDir.resolve(folder).resolve(String.format("evidence_%04d%s", i, ext));
                writeTextArtifact(filePath, targetBytes, i, rng);
            }

            Instant modified = baseTime.plus(i * 17L, ChronoUnit.MINUTES);
            Files.setLastModifiedTime(filePath, FileTime.from(modified));
        }
    }

    private static void writeTextArtifact(Path path, int targetBytes, int index, Random rng) throws IOException {
        StringBuilder sb = new StringBuilder(targetBytes + 256);
        String filler = "2026-11-15T10:15:30Z INFO ForenSync-Host-01 service=sshd status=OK session=" + index + " payload=normal_telemetry_record\n";
        int line = 0;
        while (sb.length() < targetBytes) {
            if (index % 3 == 0 && line == 5) {
                sb.append(SUSPICIOUS_LINES[index % SUSPICIOUS_LINES.length]).append('\n');
            } else if (index % 7 == 0 && line == 12) {
                sb.append("EXPORT_MARKER: confidential password dump scheduled for exfiltrate channel\n");
            } else {
                sb.append(filler);
            }
            line++;
            if (rng.nextInt(100) == 0 && sb.length() > targetBytes / 2) {
                sb.append("# checksum-marker-").append(index).append('\n');
            }
        }
        Files.writeString(path, sb.toString(), StandardCharsets.UTF_8);
    }

    private static void writeBinaryArtifact(Path path, int targetBytes, int index, Random rng) throws IOException {
        byte[] data = new byte[targetBytes];
        rng.nextBytes(data);
        // Stamp deterministic magic headers on some binary artifacts
        if (index % 2 == 0 && data.length >= 8) {
            // PNG header
            data[0] = (byte) 0x89;
            data[1] = 0x50;
            data[2] = 0x4E;
            data[3] = 0x47;
            data[4] = 0x0D;
            data[5] = 0x0A;
            data[6] = 0x1A;
            data[7] = 0x0A;
        } else if (data.length >= 4) {
            // ZIP header
            data[0] = 0x50;
            data[1] = 0x4B;
            data[2] = 0x03;
            data[3] = 0x04;
        }
        Files.write(path, data);
    }
}
