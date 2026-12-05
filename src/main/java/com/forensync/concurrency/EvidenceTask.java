package com.forensync.concurrency;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Unit of forensic work placed into {@link EvidenceTaskQueue}.
 */
public record EvidenceTask(int taskId, Path file) {
    public EvidenceTask {
        Objects.requireNonNull(file, "file must not be null");
    }
}
