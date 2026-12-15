package com.mangaflow.service;

import com.mangaflow.model.Activity;
import com.mangaflow.model.AppData;
import com.mangaflow.model.Project;
import com.mangaflow.model.StageState;
import com.mangaflow.model.StageStatus;
import com.mangaflow.model.StageType;
import com.mangaflow.model.User;
import com.mangaflow.service.structures.ActivityStack;
import com.mangaflow.service.structures.ApprovalItem;
import com.mangaflow.service.structures.PendingApprovalsQueue;
import com.mangaflow.service.structures.RecentProjectsQueue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Derives dashboard summaries from the in-memory data: KPI counts, pending
 * approvals, recent projects and activity, and per-user task queues.
 */
public class DashboardService {
    private final AppData data;

    public DashboardService(AppData data) {
        this.data = data;
    }

    public record TaskInfo(Project project, StageState stage) {
    }

    public record DashboardData(
            int totalProjects,
            int activeProjects,
            int completedProjects,
            int awaitingApprovals,
            int overdueProjects,
            int activeUsers,
            int completedThisWeek,
            int completedThisMonth,
            int pagesCompletedThisMonth,
            List<Project> recentProjects,
            List<ApprovalItem> pendingApprovals,
            List<Activity> recentActivity,
            Map<StageType, Integer> stageCounts
    ) {
    }

    public DashboardData getDashboardData() {
        List<Project> projects = data.getProjects();
        int total = projects.size();
        int completed = 0;
        int overdue = 0;
        int completedThisWeek = 0;
        int completedThisMonth = 0;
        int pagesThisMonth = 0;

        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate monthStart = today.withDayOfMonth(1);

        for (Project project : projects) {
            if (project.isCompleted()) {
                completed++;
                LocalDateTime finishedAt = project.getStage(StageType.FINAL_ADMIN).getAdminDoneAt();
                if (finishedAt != null) {
                    LocalDate finishedDate = finishedAt.toLocalDate();
                    if (!finishedDate.isBefore(weekStart)) {
                        completedThisWeek++;
                    }
                    if (!finishedDate.isBefore(monthStart)) {
                        completedThisMonth++;
                        pagesThisMonth += project.getPageCount();
                    }
                }
            } else if (project.isOverdue()) {
                overdue++;
            }
        }

        List<ApprovalItem> approvals = getPendingApprovals();
        List<Project> recent = getRecentProjects(5);
        List<Activity> activity = getRecentActivity(8);

        Map<StageType, Integer> stageCounts = new EnumMap<>(StageType.class);
        for (StageType type : StageType.values()) {
            stageCounts.put(type, 0);
        }
        for (Project project : projects) {
            if (!project.isCompleted()) {
                StageType current = project.getCurrentStage();
                stageCounts.put(current, stageCounts.get(current) + 1);
            }
        }

        int activeUsers = 0;
        for (User user : data.getUsers()) {
            if (!user.isAdmin()) {
                activeUsers++;
            }
        }

        return new DashboardData(total, total - completed, completed, approvals.size(), overdue,
                activeUsers, completedThisWeek, completedThisMonth, pagesThisMonth,
                recent, approvals, activity, stageCounts);
    }

    public List<ApprovalItem> getPendingApprovals() {
        List<ApprovalItem> items = new ArrayList<>();
        for (Project project : data.getProjects()) {
            for (StageState stage : project.getStages()) {
                if (stage.getStatus() == StageStatus.AWAITING_ADMIN) {
                    LocalDateTime submitted = stage.getLatestUserDoneAt();
                    if (submitted == null) {
                        submitted = stage.getUpdatedAt();
                    }
                    items.add(new ApprovalItem(
                            project.getId(),
                            project.getTitle(),
                            stage.getType(),
                            stage.getAssigneeUsernames(),
                            stage.getDoneCount(),
                            submitted
                    ));
                }
            }
        }
        items.sort(Comparator.comparing(ApprovalItem::submittedAt));
        PendingApprovalsQueue queue = new PendingApprovalsQueue();
        items.forEach(queue::enqueue);
        return queue.snapshot();
    }

    public List<Project> getRecentProjects(int limit) {
        List<Project> ordered = new ArrayList<>(data.getProjects());
        ordered.sort(Comparator.comparing(Project::getCreatedAt));
        RecentProjectsQueue queue = new RecentProjectsQueue(limit);
        for (Project project : ordered) {
            queue.enqueue(project);
        }
        List<Project> newestFirst = queue.newestFirst();
        if (newestFirst.size() > limit) {
            return newestFirst.subList(0, limit);
        }
        return newestFirst;
    }

    public List<Activity> getRecentActivity(int limit) {
        ActivityStack stack = new ActivityStack();
        stack.rebuild(data.getActivityLog());
        return stack.newestFirst(limit);
    }

    public List<TaskInfo> getTasksForUser(String username) {
        List<TaskInfo> tasks = new ArrayList<>();
        for (Project project : data.getProjects()) {
            for (StageState stage : project.getStages()) {
                if (stage.getAssigneeUsernames().contains(username)
                        && stage.getStatus() != StageStatus.LOCKED) {
                    tasks.add(new TaskInfo(project, stage));
                }
            }
        }
        Comparator<TaskInfo> comparator = Comparator
                .comparing((TaskInfo task) -> task.project().getDeadline(),
                        Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(task -> task.project().getTitle(), String.CASE_INSENSITIVE_ORDER);
        return SortService.mergeSort(tasks, comparator).sorted();
    }

    public int countPendingApprovals() {
        return getPendingApprovals().size();
    }

    public List<Activity> getProjectActivity(String projectId) {
        List<Activity> projectActivity = new ArrayList<>();
        for (Activity activity : data.getActivityLog()) {
            if (activity.getProjectId() != null && activity.getProjectId().equals(projectId)) {
                projectActivity.add(activity);
            }
        }
        projectActivity.sort(Comparator.comparing(Activity::getTimestamp).reversed());
        return projectActivity;
    }

    public List<Activity> getRecentActivityForUser(String username, int limit) {
        Set<String> projectIds = new HashSet<>();
        for (Project project : data.getProjects()) {
            for (StageState stage : project.getStages()) {
                if (stage.getAssigneeUsernames().contains(username)) {
                    projectIds.add(project.getId());
                }
            }
        }
        List<Activity> relevant = new ArrayList<>();
        for (Activity activity : data.getActivityLog()) {
            if (username.equals(activity.getActorUsername())
                    || (activity.getProjectId() != null
                    && projectIds.contains(activity.getProjectId()))) {
                relevant.add(activity);
            }
        }
        relevant.sort(Comparator.comparing(Activity::getTimestamp));
        ActivityStack stack = new ActivityStack();
        stack.rebuild(relevant);
        return stack.newestFirst(limit);
    }
}
