package com.mangaflow.service;

import com.mangaflow.model.Project;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Provides linear field searches and binary exact-match searches over project
 * lists, reporting how many comparisons each algorithm performed.
 */
public final class SearchService {
    private SearchService() {
    }

    public enum Field {
        ALL("All fields"),
        TITLE("Title"),
        DESCRIPTION("Description"),
        NOTES("Notes"),
        ASSIGNEE("Assignee username");

        private final String displayName;

        Field(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    public record LinearResult(List<Project> matches, long comparisons) {
    }

    public record BinaryResult(List<Project> matches, long comparisons) {
    }

    /**
     * Scans every project once in list order, counting each project examined.
     * An empty query returns no matches without any comparisons.
     */
    public static LinearResult linearSearch(List<Project> projects, String query, Field field) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Project> matches = new ArrayList<>();
        if (needle.isEmpty()) {
            return new LinearResult(matches, 0);
        }
        long comparisons = 0;
        for (Project project : projects) {
            comparisons++;
            if (matches(project, needle, field)) {
                matches.add(project);
            }
        }
        return new LinearResult(matches, comparisons);
    }

    /**
     * Searches an exact title case-insensitively. The input order is preserved
     * because the method sorts a defensive copy by title before locating the
     * lower bound and scanning the run of equal titles.
     */
    public static BinaryResult binarySearchByTitle(List<Project> sortedByTitle, String titleQuery) {
        List<Project> sorted = new ArrayList<>(sortedByTitle);
        sorted.sort(SortService.titleComparator());
        String key = titleQuery == null ? "" : titleQuery.trim();
        long[] comparisons = new long[1];
        int start = lowerBound(sorted, key, comparisons);
        List<Project> matches = new ArrayList<>();
        // Only the contiguous run of equal titles starting at the lower bound can match.
        for (int i = start; i < sorted.size(); i++) {
            comparisons[0]++;
            if (sorted.get(i).getTitle().equalsIgnoreCase(key)) {
                matches.add(sorted.get(i));
            } else {
                break;
            }
        }
        return new BinaryResult(matches, comparisons[0]);
    }

    /**
     * Searches for an exact deadline on a copy sorted by deadline, treating
     * null deadlines as later than every real date. The binary search finds
     * the first candidate on or after the key before collecting equal dates.
     */
    public static BinaryResult binarySearchByDeadline(List<Project> sortedByDeadline,
                                                      LocalDate deadline) {
        List<Project> sorted = new ArrayList<>(sortedByDeadline);
        sorted.sort(SortService.deadlineComparator());
        long[] comparisons = new long[1];
        int low = 0;
        int high = sorted.size();
        while (low < high) {
            int middle = (low + high) >>> 1;
            comparisons[0]++;
            LocalDate candidate = sorted.get(middle).getDeadline();
            if (candidate == null || candidate.isBefore(deadline)) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        List<Project> matches = new ArrayList<>();
        for (int i = low; i < sorted.size(); i++) {
            comparisons[0]++;
            LocalDate candidate = sorted.get(i).getDeadline();
            if (candidate != null && candidate.equals(deadline)) {
                matches.add(sorted.get(i));
            } else {
                break;
            }
        }
        return new BinaryResult(matches, comparisons[0]);
    }

    /**
     * Finds the first index whose title is not less than the key using
     * case-insensitive ordering.
     */
    private static int lowerBound(List<Project> sorted, String title, long[] comparisons) {
        int low = 0;
        int high = sorted.size();
        while (low < high) {
            int middle = (low + high) >>> 1;
            comparisons[0]++;
            if (String.CASE_INSENSITIVE_ORDER.compare(
                    sorted.get(middle).getTitle(), title) < 0) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        return low;
    }

    private static boolean matches(Project project, String needle, Field field) {
        return switch (field) {
            case TITLE -> contains(project.getTitle(), needle);
            case DESCRIPTION -> contains(project.getDescription(), needle);
            case NOTES -> contains(project.getQcNote(), needle)
                    || contains(project.getAdditionalNotes(), needle);
            case ASSIGNEE -> project.getStages().stream()
                    .flatMap(stage -> stage.getAssigneeUsernames().stream())
                    .anyMatch(username -> contains(username, needle));
            case ALL -> contains(project.getTitle(), needle)
                    || contains(project.getDescription(), needle)
                    || contains(project.getQcNote(), needle)
                    || contains(project.getAdditionalNotes(), needle)
                    || contains(project.getSharedDriveUrl(), needle)
                    || project.getStages().stream()
                    .flatMap(stage -> stage.getAssigneeUsernames().stream())
                    .anyMatch(username -> contains(username, needle));
        };
    }

    private static boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }
}
