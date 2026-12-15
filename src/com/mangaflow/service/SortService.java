package com.mangaflow.service;

import com.mangaflow.model.Project;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Implements a merge sort over lists using a supplied comparator, returning
 * the sorted copy with comparison and elapsed-time metrics.
 */
public final class SortService {
    private SortService() {
    }

    public enum ProjectSortField {
        TITLE("Title"),
        DEADLINE("Deadline"),
        PAGE_COUNT("Page Count"),
        PROGRESS("Progress");

        private final String displayName;

        ProjectSortField(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    public record SortResult<T>(List<T> sorted, long comparisons, long elapsedNanos) {
        public long elapsedMillis() {
            return elapsedNanos / 1_000_000;
        }
    }

    /**
     * Returns a sorted copy of the source, leaving its order untouched. The
     * result includes the number of comparator calls and the elapsed time.
     */
    public static <T> SortResult<T> mergeSort(List<T> source, Comparator<? super T> comparator) {
        long start = System.nanoTime();
        List<T> work = new ArrayList<>(source);
        if (work.size() < 2) {
            return new SortResult<>(work, 0, System.nanoTime() - start);
        }
        Object[] array = work.toArray();
        Object[] auxiliary = new Object[array.length];
        long[] comparisons = new long[1];
        mergeSort(array, auxiliary, 0, array.length - 1, comparator, comparisons);

        List<T> sorted = new ArrayList<>(array.length);
        for (Object item : array) {
            @SuppressWarnings("unchecked")
            T value = (T) item;
            sorted.add(value);
        }
        return new SortResult<>(sorted, comparisons[0], System.nanoTime() - start);
    }

    @SuppressWarnings("unchecked")
    private static <T> void mergeSort(Object[] array, Object[] auxiliary, int low, int high,
                                      Comparator<? super T> comparator, long[] comparisons) {
        if (low >= high) {
            return;
        }
        int middle = (low + high) >>> 1;
        mergeSort(array, auxiliary, low, middle, comparator, comparisons);
        mergeSort(array, auxiliary, middle + 1, high, comparator, comparisons);
        merge(array, auxiliary, low, middle, high, comparator, comparisons);
    }

    @SuppressWarnings("unchecked")
    private static <T> void merge(Object[] array, Object[] auxiliary, int low, int middle,
                                  int high, Comparator<? super T> comparator, long[] comparisons) {
        // Snapshot the range, then merge the two sorted halves back into the array.
        System.arraycopy(array, low, auxiliary, low, high - low + 1);
        int left = low;
        int right = middle + 1;
        for (int index = low; index <= high; index++) {
            if (left > middle) {
                array[index] = auxiliary[right++];
            } else if (right > high) {
                array[index] = auxiliary[left++];
            } else {
                comparisons[0]++;
                T leftValue = (T) auxiliary[left];
                T rightValue = (T) auxiliary[right];
                if (comparator.compare(leftValue, rightValue) <= 0) {
                    array[index] = auxiliary[left++];
                } else {
                    array[index] = auxiliary[right++];
                }
            }
        }
    }

    public static Comparator<Project> projectComparator(ProjectSortField field) {
        Comparator<Project> comparator = switch (field) {
            case TITLE -> Comparator.comparing(Project::getTitle, String.CASE_INSENSITIVE_ORDER);
            case DEADLINE -> Comparator.comparing(Project::getDeadline,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            case PAGE_COUNT -> Comparator.comparingInt(Project::getPageCount);
            case PROGRESS -> Comparator.comparingInt(Project::getProgressPercent)
                    .thenComparing(Project::getTitle, String.CASE_INSENSITIVE_ORDER);
        };
        return comparator.thenComparing(Project::getId);
    }

    public static Comparator<Project> titleComparator() {
        return Comparator.comparing(Project::getTitle, String.CASE_INSENSITIVE_ORDER);
    }

    public static Comparator<Project> deadlineComparator() {
        return Comparator.comparing(Project::getDeadline,
                Comparator.nullsLast(Comparator.naturalOrder()));
    }
}
