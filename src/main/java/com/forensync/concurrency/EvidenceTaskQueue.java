package com.forensync.concurrency;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Custom bounded, thread-safe producer-consumer task queue implemented with
 * intrinsic {@code synchronized} locking and {@code wait()} / {@code notifyAll()}.
 */
public final class EvidenceTaskQueue {

    private final Deque<EvidenceTask> queue;
    private final int capacity;
    private boolean closed = false;
    private long waitEvents = 0L;

    public EvidenceTaskQueue(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Queue capacity must be >= 1");
        }
        this.capacity = capacity;
        this.queue = new ArrayDeque<>(Math.min(capacity, 1024));
    }

    /**
     * Enqueues a task, blocking if the queue is currently full.
     *
     * @throws IllegalStateException if the queue has already been closed
     */
    public synchronized void enqueue(EvidenceTask task) throws InterruptedException {
        if (task == null) {
            throw new IllegalArgumentException("task must not be null");
        }
        while (queue.size() >= capacity && !closed) {
            waitEvents++;
            wait();
        }
        if (closed) {
            throw new IllegalStateException("Cannot enqueue into a closed EvidenceTaskQueue");
        }
        queue.addLast(task);
        notifyAll();
    }

    /**
     * Dequeues the next task, blocking while empty until a task arrives or the queue is closed.
     *
     * @return the next {@link EvidenceTask}, or {@code null} when closed and drained
     */
    public synchronized EvidenceTask dequeue() throws InterruptedException {
        while (queue.isEmpty() && !closed) {
            waitEvents++;
            wait();
        }
        if (queue.isEmpty()) {
            return null;
        }
        EvidenceTask task = queue.removeFirst();
        notifyAll();
        return task;
    }

    /**
     * Signals that no further tasks will be added and wakes all waiting threads.
     */
    public synchronized void close() {
        closed = true;
        notifyAll();
    }

    public synchronized int size() {
        return queue.size();
    }

    public synchronized boolean isClosed() {
        return closed;
    }

    public synchronized long getWaitEvents() {
        return waitEvents;
    }
}
