package com.mangaflow.controller;

import com.mangaflow.model.Role;
import com.mangaflow.model.StageType;
import com.mangaflow.model.User;
import com.mangaflow.service.DashboardService;
import com.mangaflow.service.WorkflowException;

import java.util.List;

/**
 * Coordinates general-user task screens, exposing assigned tasks and
 * delegating submission and undo actions to the workflow service.
 */
public class UserTaskController {
    private final AppContext context;

    public UserTaskController(AppContext context) {
        this.context = context;
    }

    public List<DashboardService.TaskInfo> getCurrentUserTasks() {
        return context.getDashboardService().getTasksForUser(requireGeneralUser().getUsername());
    }

    public void markDone(String projectId, StageType type) {
        User user = requireGeneralUser();
        context.getWorkflowService().markUserDone(user, projectId, type);
        context.save();
    }

    public void undoDone(String projectId, StageType type) {
        User user = requireGeneralUser();
        context.getWorkflowService().undoUserDone(user, projectId, type);
        context.save();
    }

    private User requireGeneralUser() {
        User user = context.getCurrentUser();
        if (user == null || user.getRole() == Role.ADMIN) {
            throw new WorkflowException("A signed-in general user is required.");
        }
        return user;
    }
}
