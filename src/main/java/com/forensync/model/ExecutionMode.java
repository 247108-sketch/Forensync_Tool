package com.forensync.model;

/**
 * Execution strategies supported by ForenSync for performance comparison.
 */
public enum ExecutionMode {
    SEQUENTIAL("Sequential (Single-Thread + Seq MergeSort)"),
    THREAD_QUEUE("Threads + Synchronized TaskQueue + Parallel MergeSort"),
    FORK_JOIN("Fork/Join Pool + Parallel MergeSort");

    private final String displayName;

    ExecutionMode(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
