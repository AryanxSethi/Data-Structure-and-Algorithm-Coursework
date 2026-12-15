package com.mangaflow.service;

import com.mangaflow.model.ActivityType;
import com.mangaflow.model.AppData;
import com.mangaflow.model.Project;
import com.mangaflow.model.Role;
import com.mangaflow.model.StageState;
import com.mangaflow.model.StageStatus;
import com.mangaflow.model.StageType;
import com.mangaflow.model.User;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Enforces the stage lifecycle: role-checked assignments, user submissions,
 * admin approval that unlocks the next stage, rework and voluntary undo.
 */
public class WorkflowService {
    private final AppData data;
    private final ActivityService activity;

    public WorkflowService(AppData data, ActivityService activity) {
        this.data = data;
        this.activity = activity;
    }

    public void assignUsers(User actor, String projectId, StageType type, Collection<String> usernames) {
        ensureAdmin(actor);
        Project project = requireProject(projectId);
        if (type.isFinal()) {
            throw new WorkflowException("The final admin check does not require user assignments.");
        }
        StageState stage = project.getStage(type);
        if (stage.getStatus() == StageStatus.LOCKED) {
            throw new WorkflowException("This stage is locked until the previous stage is completed.");
        }
        if (stage.getStatus() == StageStatus.COMPLETED) {
            throw new WorkflowException("This stage is already completed.");
        }
        if (stage.getStatus() == StageStatus.AWAITING_ADMIN) {
            throw new WorkflowException("Request rework before changing assignees for a submitted stage.");
        }

        Set<String> unique = new LinkedHashSet<>();
        for (String username : usernames) {
            if (username != null && !username.isBlank()) {
                unique.add(username.trim());
            }
        }
        List<User> selected = new ArrayList<>();
        for (String username : unique) {
            User user = data.findUser(username)
                    .orElseThrow(() -> new WorkflowException("User not found: " + username));
            if (user.isAdmin()) {
                throw new WorkflowException("The administrator cannot be assigned to a stage.");
            }
            if (user.getRole() != type.getRequiredRole()) {
                throw new WorkflowException(type.getDisplayName() + " requires a "
                        + type.getRequiredRole().getDisplayName() + " account. "
                        + user.getFullName() + " is a " + user.getRole().getDisplayName() + ".");
            }
            selected.add(user);
        }

        stage.setAssigneeUsernames(selected.stream().map(User::getUsername).collect(Collectors.toList()));
        stage.getUserDoneAt().keySet().removeIf(username -> !unique.contains(username));

        if (selected.isEmpty()) {
            stage.setStatus(StageStatus.UNASSIGNED);
        } else if (stage.areAllUsersDone()) {
            stage.setStatus(StageStatus.AWAITING_ADMIN);
        } else {
            stage.setStatus(StageStatus.IN_PROGRESS);
        }
        project.setUpdatedAt(LocalDateTime.now());

        String assigneeText = selected.isEmpty()
                ? "no users"
                : selected.stream().map(User::getFullName).collect(Collectors.joining(", "));
        activity.log(actor, ActivityType.ASSIGNEES_UPDATED, project, type,
                "Updated " + type.getDisplayName() + " assignees for '" + project.getTitle()
                        + "': " + assigneeText + ".");
    }

    /**
     * Records one assignee's submission; once every assignee has submitted,
     * the stage advances to {@link StageStatus#AWAITING_ADMIN}.
     */
    public void markUserDone(User actor, String projectId, StageType type) {
        ensureGeneralUser(actor);
        Project project = requireProject(projectId);
        if (type.isFinal()) {
            throw new WorkflowException("The final admin check is completed by the administrator.");
        }
        StageState stage = project.getStage(type);
        if (!stage.getAssigneeUsernames().contains(actor.getUsername())) {
            throw new WorkflowException("You are not assigned to this stage.");
        }
        if (stage.getStatus() != StageStatus.IN_PROGRESS) {
            throw new WorkflowException("This stage is not open for submission.");
        }
        if (stage.isUserDone(actor.getUsername())) {
            throw new WorkflowException("You have already submitted your part for this stage.");
        }
        stage.markUserDone(actor.getUsername(), LocalDateTime.now());
        if (stage.areAllUsersDone()) {
            stage.setStatus(StageStatus.AWAITING_ADMIN);
        }
        project.setUpdatedAt(LocalDateTime.now());
        activity.log(actor, ActivityType.USER_SUBMITTED, project, type,
                actor.getFullName() + " submitted " + type.getDisplayName()
                        + " for '" + project.getTitle() + "'.");
    }

    /**
     * Withdraws the actor's own submission before approval, returning an
     * awaiting stage to in-progress or unassigned.
     */
    public void undoUserDone(User actor, String projectId, StageType type) {
        ensureGeneralUser(actor);
        Project project = requireProject(projectId);
        if (type.isFinal()) {
            throw new WorkflowException("The final admin check cannot be undone here.");
        }
        StageState stage = project.getStage(type);
        if (!stage.getAssigneeUsernames().contains(actor.getUsername())) {
            throw new WorkflowException("You are not assigned to this stage.");
        }
        if (stage.getStatus() == StageStatus.COMPLETED) {
            throw new WorkflowException("The administrator already approved this stage.");
        }
        if (!stage.isUserDone(actor.getUsername())) {
            throw new WorkflowException("You have not submitted this stage yet.");
        }
        stage.undoUserDone(actor.getUsername());
        if (stage.getStatus() == StageStatus.AWAITING_ADMIN) {
            stage.setStatus(stage.getAssigneeUsernames().isEmpty()
                    ? StageStatus.UNASSIGNED : StageStatus.IN_PROGRESS);
        }
        project.setUpdatedAt(LocalDateTime.now());
        activity.log(actor, ActivityType.USER_UNDONE, project, type,
                actor.getFullName() + " withdrew their submission for " + type.getDisplayName()
                        + " on '" + project.getTitle() + "'.");
    }

    /**
     * Completes an awaiting regular stage and unlocks the next one, or marks
     * the project complete when the final admin check is approved.
     */
    public void approveStage(User actor, String projectId, StageType type) {
        ensureAdmin(actor);
        Project project = requireProject(projectId);
        StageState stage = project.getStage(type);

        if (type.isFinal()) {
            StageState previous = project.getStage(StageType.QC_TRANSLATE);
            if (previous.getStatus() != StageStatus.COMPLETED) {
                throw new WorkflowException("The previous QC stage must be completed first.");
            }
            if (stage.getStatus() == StageStatus.COMPLETED) {
                throw new WorkflowException("The final admin check is already completed.");
            }
            if (stage.getStatus() != StageStatus.IN_PROGRESS) {
                throw new WorkflowException("The final admin check is not ready.");
            }
            stage.setAdminDoneAt(LocalDateTime.now());
            stage.setStatus(StageStatus.COMPLETED);
            project.setUpdatedAt(LocalDateTime.now());
            activity.log(actor, ActivityType.FINAL_CHECK_COMPLETED, project, StageType.FINAL_ADMIN,
                    "Admin completed the final check for '" + project.getTitle() + "'. Project complete.");
            return;
        }

        if (stage.getStatus() != StageStatus.AWAITING_ADMIN) {
            throw new WorkflowException("All assigned users must submit before the admin can approve.");
        }
        if (!stage.areAllUsersDone()) {
            throw new WorkflowException("Not every assigned user has submitted yet.");
        }
        stage.setAdminDoneAt(LocalDateTime.now());
        stage.setStatus(StageStatus.COMPLETED);
        StageState next = project.getNextStage(type);
        if (next != null) {
            // The final stage is admin-only, so it opens directly; other stages
            // wait unassigned until cleaners, translators or QC users are picked.
            if (next.getType().isFinal()) {
                next.setStatus(StageStatus.IN_PROGRESS);
            } else if (next.getAssigneeUsernames().isEmpty()) {
                next.setStatus(StageStatus.UNASSIGNED);
            } else {
                next.setStatus(StageStatus.IN_PROGRESS);
            }
        }
        project.setUpdatedAt(LocalDateTime.now());
        activity.log(actor, ActivityType.ADMIN_APPROVED, project, type,
                "Admin approved " + type.getDisplayName() + " for '" + project.getTitle() + "'.");
    }

    /**
     * Sends a submitted stage back for rework, clearing every user tick and
     * the admin timestamp and storing the required rework note.
     */
    public void requestRework(User actor, String projectId, StageType type, String note) {
        ensureAdmin(actor);
        if (type.isFinal()) {
            throw new WorkflowException("The final admin check cannot be sent back.");
        }
        if (note == null || note.trim().isEmpty()) {
            throw new WorkflowException("A rework note is required.");
        }
        Project project = requireProject(projectId);
        StageState stage = project.getStage(type);
        if (stage.getStatus() != StageStatus.AWAITING_ADMIN) {
            throw new WorkflowException("Only a stage awaiting admin approval can be sent back.");
        }
        stage.clearUserTicks();
        stage.setAdminDoneAt(null);
        stage.setNote(note.trim());
        stage.setStatus(stage.getAssigneeUsernames().isEmpty()
                ? StageStatus.UNASSIGNED : StageStatus.IN_PROGRESS);
        project.setUpdatedAt(LocalDateTime.now());
        activity.log(actor, ActivityType.REWORK_REQUESTED, project, type,
                "Admin requested rework for " + type.getDisplayName() + " on '"
                        + project.getTitle() + "'. Note: " + note.trim());
    }

    private Project requireProject(String projectId) {
        return data.findProject(projectId)
                .orElseThrow(() -> new WorkflowException("Project not found: " + projectId));
    }

    private void ensureAdmin(User actor) {
        if (actor == null || actor.getRole() != Role.ADMIN) {
            throw new WorkflowException("Administrator access is required.");
        }
    }

    private void ensureGeneralUser(User actor) {
        if (actor == null || actor.getRole() == Role.ADMIN) {
            throw new WorkflowException("This action is only available to assigned general users.");
        }
    }
}
