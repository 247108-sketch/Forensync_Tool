package com.forensync.sort;

import com.forensync.model.TimelineEvent;

import java.util.Arrays;
import java.util.List;

/**
 * Single-threaded top-down Merge Sort for chronological forensic timelines.
 */
public final class SequentialMergeSort {

    private SequentialMergeSort() {
    }

    public static List<TimelineEvent> sort(TimelineEvent[] events) {
        if (events == null || events.length == 0) {
            return List.of();
        }
        TimelineEvent[] working = Arrays.copyOf(events, events.length);
        if (working.length > 1) {
            TimelineEvent[] scratch = new TimelineEvent[working.length];
            sortRange(working, scratch, 0, working.length);
        }
        return Arrays.asList(working);
    }

    public static void sortInPlace(TimelineEvent[] array) {
        if (array == null || array.length <= 1) {
            return;
        }
        TimelineEvent[] scratch = new TimelineEvent[array.length];
        sortRange(array, scratch, 0, array.length);
    }

    public static void sortRange(TimelineEvent[] array, TimelineEvent[] scratch, int left, int right) {
        if (right - left <= 1) {
            return;
        }
        int mid = left + (right - left) / 2;
        sortRange(array, scratch, left, mid);
        sortRange(array, scratch, mid, right);
        merge(array, scratch, left, mid, right);
    }

    public static void merge(TimelineEvent[] array, TimelineEvent[] scratch, int left, int mid, int right) {
        if (array[mid - 1].compareTo(array[mid]) <= 0) {
            return;
        }
        int i = left;
        int j = mid;
        int k = left;

        while (i < mid && j < right) {
            if (array[i].compareTo(array[j]) <= 0) {
                scratch[k++] = array[i++];
            } else {
                scratch[k++] = array[j++];
            }
        }
        while (i < mid) {
            scratch[k++] = array[i++];
        }
        while (j < right) {
            scratch[k++] = array[j++];
        }
        System.arraycopy(scratch, left, array, left, right - left);
    }
}
