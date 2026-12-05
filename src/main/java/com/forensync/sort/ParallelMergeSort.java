package com.forensync.sort;

import com.forensync.model.TimelineEvent;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveAction;

/**
 * Parallel divide-and-conquer Merge Sort implemented using {@link ForkJoinPool} and {@link RecursiveAction}.
 */
public final class ParallelMergeSort {

    private ParallelMergeSort() {
    }

    public static List<TimelineEvent> sort(TimelineEvent[] events, int parallelism, int threshold) {
        if (events == null || events.length == 0) {
            return List.of();
        }
        TimelineEvent[] working = Arrays.copyOf(events, events.length);
        if (working.length <= 1) {
            return Arrays.asList(working);
        }
        if (working.length <= threshold || parallelism <= 1) {
            SequentialMergeSort.sortInPlace(working);
            return Arrays.asList(working);
        }

        TimelineEvent[] scratch = new TimelineEvent[working.length];
        try (ForkJoinPool pool = new ForkJoinPool(parallelism)) {
            pool.invoke(new MergeSortTask(working, scratch, 0, working.length, threshold));
        }
        return Arrays.asList(working);
    }

    /**
     * Sorts using an already-running {@link ForkJoinPool} to avoid pool creation overhead.
     */
    public static List<TimelineEvent> sortWithPool(
            TimelineEvent[] events,
            ForkJoinPool pool,
            int threshold
    ) {
        if (events == null || events.length == 0) {
            return List.of();
        }
        TimelineEvent[] working = Arrays.copyOf(events, events.length);
        if (working.length <= 1) {
            return Arrays.asList(working);
        }
        if (working.length <= threshold || pool.getParallelism() <= 1) {
            SequentialMergeSort.sortInPlace(working);
            return Arrays.asList(working);
        }
        TimelineEvent[] scratch = new TimelineEvent[working.length];
        pool.invoke(new MergeSortTask(working, scratch, 0, working.length, threshold));
        return Arrays.asList(working);
    }

    private static final class MergeSortTask extends RecursiveAction {
        private final TimelineEvent[] array;
        private final TimelineEvent[] scratch;
        private final int left;
        private final int right;
        private final int threshold;

        private MergeSortTask(TimelineEvent[] array, TimelineEvent[] scratch, int left, int right, int threshold) {
            this.array = array;
            this.scratch = scratch;
            this.left = left;
            this.right = right;
            this.threshold = threshold;
        }

        @Override
        protected void compute() {
            int length = right - left;
            if (length <= threshold) {
                SequentialMergeSort.sortRange(array, scratch, left, right);
                return;
            }
            int mid = left + length / 2;
            MergeSortTask leftTask = new MergeSortTask(array, scratch, left, mid, threshold);
            MergeSortTask rightTask = new MergeSortTask(array, scratch, mid, right, threshold);
            invokeAll(leftTask, rightTask);
            SequentialMergeSort.merge(array, scratch, left, mid, right);
        }
    }
}
