package com.mangaflow.model;

/**
 * Lifecycle states of a project, with the display labels used by the UI.
 */
public enum ProjectStatus {
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed");

    private final String displayName;

    ProjectStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
