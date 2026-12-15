package com.mangaflow.model;

/**
 * The ordered production stages of the workflow, each declaring the role
 * required to work on it and a short description.
 */
public enum StageType {
    REDRAW("Redraw / Cleaning", Role.CLEANER, "Redraw damaged areas and clean the raw manga pages."),
    QC_REDRAW("QC - Redraw", Role.QC, "Quality check the redrawn and cleaned pages."),
    TRANSLATE("Translate", Role.TRANSLATOR, "Translate the cleaned pages."),
    QC_TRANSLATE("QC - Translation", Role.QC, "Quality check the translated pages."),
    FINAL_ADMIN("Final Admin Check", Role.ADMIN, "Final review and project sign-off.");

    private final String displayName;
    private final Role requiredRole;
    private final String description;

    StageType(String displayName, Role requiredRole, String description) {
        this.displayName = displayName;
        this.requiredRole = requiredRole;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Role getRequiredRole() {
        return requiredRole;
    }

    public String getDescription() {
        return description;
    }

    public boolean isFinal() {
        return this == FINAL_ADMIN;
    }

    public boolean requiresAssignees() {
        return this != FINAL_ADMIN;
    }

    public int getOrder() {
        return ordinal() + 1;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
