package com.mangaflow.controller;

import com.mangaflow.model.Activity;
import com.mangaflow.model.Project;
import com.mangaflow.model.ProjectDraft;
import com.mangaflow.model.Role;
import com.mangaflow.model.StageType;
import com.mangaflow.model.User;
import com.mangaflow.service.DashboardService;
import com.mangaflow.service.SearchService;
import com.mangaflow.service.SortService;
import com.mangaflow.service.ValidationException;
import com.mangaflow.service.WorkflowException;
import com.mangaflow.service.structures.ApprovalItem;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Coordinates administrator screens with the project, user, workflow and
 * dashboard services, saving the database after every mutating action.
 */
public class AdminController {
    private final AppContext context;

    public AdminController(AppContext context) {
        this.context = context;
    }

    public enum ProjectSearchMode {
        ALL("All fields (linear)", SearchService.Field.ALL),
        TITLE("Title contains (linear)", SearchService.Field.TITLE),
        TITLE_EXACT("Title exact (binary)", null),
        DESCRIPTION("Description (linear)", SearchService.Field.DESCRIPTION),
        NOTES("Notes (linear)", SearchService.Field.NOTES),
        ASSIGNEE("Assignee username (linear)", SearchService.Field.ASSIGNEE),
        DEADLINE_EXACT("Deadline exact (binary)", null);

        private final String label;
        private final SearchService.Field field;

        ProjectSearchMode(String label, SearchService.Field field) {
            this.label = label;
            this.field = field;
        }

        public SearchService.Field getField() {
            return field;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public record ProjectListResult(List<Project> projects, String note) {
    }

    public DashboardService.DashboardData getDashboardData() {
        return context.getDashboardService().getDashboardData();
    }

    public List<Project> getAllProjects() {
        return context.getProjectService().getAllProjects();
    }

    public List<User> getAllUsers() {
        List<User> users = context.getUserService().getAllUsers();
        users.sort(Comparator.comparing(User::getRole)
                .thenComparing(User::getFullName, String.CASE_INSENSITIVE_ORDER));
        return users;
    }

    public List<User> getUsersByRole(Role role) {
        return context.getUserService().getUsersByRole(role);
    }

    public List<ApprovalItem> getPendingApprovals() {
        return context.getDashboardService().getPendingApprovals();
    }

    public List<Activity> getProjectActivity(String projectId) {
        return context.getDashboardService().getProjectActivity(projectId);
    }

    public String resolveUserName(String username) {
        return context.getUserService().findUser(username)
                .map(User::getFullName)
                .orElse(username);
    }

    public Project createProject(ProjectDraft draft) {
        User admin = requireAdmin();
        Project project = context.getProjectService().createProject(admin, draft);
        context.save();
        return project;
    }

    public void updateProject(String projectId, ProjectDraft draft) {
        User admin = requireAdmin();
        context.getProjectService().updateProject(admin, projectId, draft);
        context.save();
    }

    public void deleteProject(String projectId) {
        User admin = requireAdmin();
        context.getProjectService().deleteProject(admin, projectId);
        context.save();
    }

    public void assignUsers(String projectId, StageType type, List<String> usernames) {
        User admin = requireAdmin();
        context.getWorkflowService().assignUsers(admin, projectId, type, usernames);
        context.save();
    }

    public void approveStage(String projectId, StageType type) {
        User admin = requireAdmin();
        context.getWorkflowService().approveStage(admin, projectId, type);
        context.save();
    }

    public void requestRework(String projectId, StageType type, String note) {
        User admin = requireAdmin();
        context.getWorkflowService().requestRework(admin, projectId, type, note);
        context.save();
    }

    public User createUser(String fullName, String username, String password,
                           String confirmPassword, Role role) {
        User admin = requireAdmin();
        User user = context.getUserService().createUser(admin, fullName, username, password,
                confirmPassword, role);
        context.getCredentialExportService().recordPassword(user.getUsername(), password);
        context.save();
        return user;
    }

    public void updateUser(User target, String fullName, Role role, String newPassword,
                           String confirmPassword) {
        User admin = requireAdmin();
        context.getUserService().updateUser(admin, target, fullName, role, newPassword, confirmPassword);
        if (newPassword != null && !newPassword.isBlank()) {
            context.getCredentialExportService().recordPassword(target.getUsername(), newPassword);
        }
        context.save();
    }

    public void deleteUser(User target) {
        User admin = requireAdmin();
        String username = target.getUsername();
        context.getUserService().deleteUser(admin, target);
        context.getCredentialExportService().removeUser(username);
        context.save();
    }

    public ProjectListResult queryProjects(String query, ProjectSearchMode mode,
                                           LocalDate deadlineKey,
                                           SortService.ProjectSortField sortField,
                                           boolean ascending) {
        ProjectSearchMode searchMode = mode == null ? ProjectSearchMode.ALL : mode;
        SortService.ProjectSortField field = sortField == null
                ? SortService.ProjectSortField.TITLE : sortField;
        String text = query == null ? "" : query.trim();
        List<Project> allProjects = context.getProjectService().getAllProjects();

        List<Project> found;
        String searchNote;
        if (searchMode == ProjectSearchMode.DEADLINE_EXACT) {
            if (deadlineKey == null) {
                throw new ValidationException("search", "Enter a deadline (yyyy-MM-dd) to search for.");
            }
            SearchService.BinaryResult result =
                    SearchService.binarySearchByDeadline(allProjects, deadlineKey);
            found = result.matches();
            searchNote = "Binary search on deadline: " + result.comparisons()
                    + " comparisons, " + found.size() + " match(es).";
        } else if (searchMode == ProjectSearchMode.TITLE_EXACT) {
            if (text.isEmpty()) {
                throw new ValidationException("search", "Enter a title to search for.");
            }
            SearchService.BinaryResult result =
                    SearchService.binarySearchByTitle(allProjects, text);
            found = result.matches();
            searchNote = "Binary search on title: " + result.comparisons()
                    + " comparisons, " + found.size() + " match(es).";
        } else if (text.isEmpty()) {
            found = allProjects;
            searchNote = "Showing all projects.";
        } else {
            SearchService.LinearResult result =
                    SearchService.linearSearch(allProjects, text, searchMode.getField());
            found = result.matches();
            searchNote = String.format(Locale.ROOT,
                    "Linear search on %s: %d projects scanned, %d match(es).",
                    searchMode.getField(), result.comparisons(), found.size());
        }

        SortService.SortResult<Project> sorted =
                SortService.mergeSort(found, SortService.projectComparator(field));
        List<Project> resultList = new ArrayList<>(sorted.sorted());
        if (!ascending) {
            Collections.reverse(resultList);
        }
        String sortNote = String.format(Locale.ROOT,
                "Merge sort by %s (%s): %,d comparisons, %d ms.",
                field, ascending ? "ascending" : "descending",
                sorted.comparisons(), sorted.elapsedMillis());
        return new ProjectListResult(resultList, searchNote + " " + sortNote);
    }

    private User requireAdmin() {
        User admin = context.getCurrentUser();
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw new WorkflowException("Administrator access is required.");
        }
        return admin;
    }
}
