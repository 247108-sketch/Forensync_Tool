package com.forensync;

import com.forensync.TestRunner.TestCase;
import com.forensync.model.TimelineEvent;
import com.forensync.model.TimelineEvent.EventType;
import com.forensync.sort.ParallelMergeSort;
import com.forensync.sort.SequentialMergeSort;

import java.time.Instant;
import java.util.List;
import java.util.Random;

public final class MergeSortTest {

    @TestCase
    public void parallelAndSequentialMergeSortMatchOnLargeRandomDataset() {
        Random rng = new Random(42L);
        Instant base = Instant.parse("2026-01-01T00:00:00Z");
        int count = 4000;
        TimelineEvent[] input = new TimelineEvent[count];
        EventType[] types = EventType.values();

        for (int i = 0; i < count; i++) {
            long offsetSec = rng.nextInt(100_000);
            input[i] = new TimelineEvent(
                    base.plusSeconds(offsetSec),
                    types[rng.nextInt(types.length)],
                    "dir/file_" + rng.nextInt(500) + ".log",
                    "event-" + i
            );
        }

        List<TimelineEvent> seqSorted = SequentialMergeSort.sort(input);
        List<TimelineEvent> parSorted = ParallelMergeSort.sort(input, 4, 64);

        Assertions.assertEquals(count, seqSorted.size(), "Sequential output size");
        Assertions.assertEquals(seqSorted, parSorted, "Parallel Merge Sort must exactly equal Sequential Merge Sort");

        for (int i = 1; i < parSorted.size(); i++) {
            Assertions.assertTrue(
                    parSorted.get(i - 1).compareTo(parSorted.get(i)) <= 0,
                    "Timeline must be monotonically non-decreasing at index " + i
            );
        }
    }

    @TestCase
    public void handlesEmptyAndSingleElementInputs() {
        Assertions.assertEquals(0, SequentialMergeSort.sort(new TimelineEvent[0]).size(), "Empty sequential sort");
        Assertions.assertEquals(0, ParallelMergeSort.sort(new TimelineEvent[0], 4, 4).size(), "Empty parallel sort");

        TimelineEvent single = new TimelineEvent(Instant.now(), EventType.CREATED, "a.txt", "created");
        List<TimelineEvent> parSingle = ParallelMergeSort.sort(new TimelineEvent[]{single}, 4, 4);
        Assertions.assertEquals(List.of(single), parSingle, "Single element sort");
    }
}
