package com.mangaflow.model;

/**
 * Workflow roles assigned to user accounts; each stage type requires one of
 * these roles for its assignees.
 */
public enum Role {
    ADMIN("Admin"),
    CLEANER("Cleaner"),
    TRANSLATOR("Translator"),
    QC("Quality Checker");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isAdmin() {
        return this == ADMIN;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
