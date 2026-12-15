package com.mangaflow.model;

/**
 * Lifecycle states of an individual workflow stage, from locked through
 * submission and admin approval.
 */
public enum StageStatus {
    LOCKED("Locked"),
    UNASSIGNED("Unassigned"),
    IN_PROGRESS("In Progress"),
    AWAITING_ADMIN("Awaiting Admin"),
    COMPLETED("Completed");

    private final String displayName;

    StageStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isActive() {
        return this == IN_PROGRESS || this == AWAITING_ADMIN;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
