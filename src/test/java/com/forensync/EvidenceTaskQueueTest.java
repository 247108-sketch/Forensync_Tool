package com.forensync;

import com.forensync.TestRunner.TestCase;
import com.forensync.concurrency.EvidenceTask;
import com.forensync.concurrency.EvidenceTaskQueue;

import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public final class EvidenceTaskQueueTest {

    @TestCase
    public void handlesBoundedConcurrentProducerAndMultipleConsumersWithoutLoss() throws Exception {
        final int totalTasks = 500;
        final EvidenceTaskQueue queue = new EvidenceTaskQueue(8);
        Set<Integer> consumedIds = ConcurrentHashMap.newKeySet();
        AtomicInteger duplicates = new AtomicInteger(0);

        Thread producer = new Thread(() -> {
            try {
                for (int i = 0; i < totalTasks; i++) {
                    queue.enqueue(new EvidenceTask(i, Path.of("file_" + i + ".txt")));
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                queue.close();
            }
        });

        Thread[] consumers = new Thread[4];
        for (int c = 0; c < consumers.length; c++) {
            consumers[c] = new Thread(() -> {
                try {
                    EvidenceTask task;
                    while ((task = queue.dequeue()) != null) {
                        if (!consumedIds.add(task.taskId())) {
                            duplicates.incrementAndGet();
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        producer.start();
        for (Thread consumer : consumers) {
            consumer.start();
        }
        producer.join(5000);
        for (Thread consumer : consumers) {
            consumer.join(5000);
        }

        Assertions.assertTrue(queue.isClosed(), "Queue must be closed after producer finishes");
        Assertions.assertEquals(0, queue.size(), "Queue must be drained");
        Assertions.assertEquals(0, duplicates.get(), "No duplicate tasks consumed");
        Assertions.assertEquals(totalTasks, consumedIds.size(), "All produced tasks must be consumed");
    }
}
