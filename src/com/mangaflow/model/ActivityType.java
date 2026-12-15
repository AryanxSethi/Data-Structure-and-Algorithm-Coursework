package com.mangaflow.model;

/**
 * Categories of auditable events, each carrying the label shown in activity
 * tables and project history.
 */
public enum ActivityType {
    PROJECT_CREATED("Project created"),
    PROJECT_UPDATED("Project updated"),
    PROJECT_DELETED("Project deleted"),
    ASSIGNEES_UPDATED("Assignees updated"),
    USER_SUBMITTED("User submitted work"),
    USER_UNDONE("User submission withdrawn"),
    ADMIN_APPROVED("Stage approved"),
    REWORK_REQUESTED("Rework requested"),
    FINAL_CHECK_COMPLETED("Final check completed"),
    USER_CREATED("User account created"),
    USER_UPDATED("User account updated"),
    USER_DELETED("User account deleted"),
    PASSWORD_RESET("Password reset");

    private final String displayName;

    ActivityType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
