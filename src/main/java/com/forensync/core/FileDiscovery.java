package com.forensync.core;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Discovers regular evidence files recursively under a target directory.
 */
public final class FileDiscovery {

    private FileDiscovery() {
    }

    /**
     * Walks the target directory without following symlinks and returns a deterministically sorted list of files.
     */
    public static List<Path> discoverFiles(Path targetDirectory) throws IOException {
        if (!Files.exists(targetDirectory)) {
            throw new IOException("Target path does not exist: " + targetDirectory);
        }
        if (Files.isRegularFile(targetDirectory)) {
            return List.of(targetDirectory.toAbsolutePath().normalize());
        }
        if (!Files.isDirectory(targetDirectory)) {
            throw new IOException("Target path is not a directory or regular file: " + targetDirectory);
        }

        List<Path> files = new ArrayList<>();
        Path normalizedRoot = targetDirectory.toAbsolutePath().normalize();

        Files.walkFileTree(normalizedRoot, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (attrs.isRegularFile() || attrs.isSymbolicLink()) {
                    files.add(file);
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException exc) {
                // Continue traversal even if an individual file/directory is protected
                return FileVisitResult.CONTINUE;
            }
        });

        files.sort(Comparator.comparing(p -> EvidenceProcessor.toUnixRelativePath(normalizedRoot, p)));
        return files;
    }
}
