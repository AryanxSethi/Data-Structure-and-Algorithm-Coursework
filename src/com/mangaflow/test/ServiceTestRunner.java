package com.mangaflow.test;

import com.mangaflow.controller.AppContext;
import com.mangaflow.model.Activity;
import com.mangaflow.model.AppData;
import com.mangaflow.model.Project;
import com.mangaflow.model.ProjectDraft;
import com.mangaflow.model.Role;
import com.mangaflow.model.StageState;
import com.mangaflow.model.StageStatus;
import com.mangaflow.model.StageType;
import com.mangaflow.model.User;
import com.mangaflow.service.ActivityService;
import com.mangaflow.service.CredentialExportService;
import com.mangaflow.service.DashboardService;
import com.mangaflow.service.PersistenceService;
import com.mangaflow.service.ProjectService;
import com.mangaflow.service.SearchService;
import com.mangaflow.service.SeedDataService;
import com.mangaflow.service.SortService;
import com.mangaflow.service.UserService;
import com.mangaflow.service.ValidationException;
import com.mangaflow.service.ValidationService;
import com.mangaflow.service.WorkflowException;
import com.mangaflow.service.WorkflowService;
import com.mangaflow.service.structures.ActivityStack;
import com.mangaflow.service.structures.ApprovalItem;
import com.mangaflow.service.structures.PendingApprovalsQueue;
import com.mangaflow.service.structures.RecentProjectsQueue;
import com.mangaflow.util.AppPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Console test runner that exercises services, persistence and data
 * structures against seeded data without launching the GUI.
 */
public final class ServiceTestRunner {
    private static int passed;
    private static int failed;

    private ServiceTestRunner() {
    }

    public static void main(String[] args) {
        run("Seed data", ServiceTestRunner::testSeedData);
        run("Authentication and user CRUD", ServiceTestRunner::testUserCrud);
        run("Project validation and CRUD", ServiceTestRunner::testProjectCrud);
        run("Full workflow", ServiceTestRunner::testFullWorkflow);
        run("Rework and undo", ServiceTestRunner::testReworkAndUndo);
        run("Workflow guards", ServiceTestRunner::testWorkflowGuards);
        run("Merge sort and binary search", ServiceTestRunner::testSearchAndSort);
        run("Queues and stack", ServiceTestRunner::testStructures);
        run("Dashboard service", ServiceTestRunner::testDashboard);
        run("Persistence", ServiceTestRunner::testPersistence);
        run("Credential export", ServiceTestRunner::testCredentialExport);
        run("App home and bootstrap", ServiceTestRunner::testAppHome);

        System.out.println();
        System.out.println("Tests passed: " + passed);
        System.out.println("Tests failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testSeedData() {
        Fixture fixture = new Fixture();
        check(fixture.data.getUsers().size() == 6, "Expected 6 seeded users");
        check(fixture.data.getProjects().size() == 7, "Expected 7 seeded projects");
        check(fixture.users.authenticate("admin", "admin123").isPresent(),
                "Admin seed login should work");
        check(fixture.users.authenticate("clean1", "clean123").isPresent(),
                "Cleaner seed login should work");
        check(fixture.users.authenticate("admin", "wrong").isEmpty(),
                "Wrong password must fail");

        List<Activity> log = fixture.data.getActivityLog();
        check(!log.isEmpty(), "Seed activity should be recorded");
        for (int i = 1; i < log.size(); i++) {
            check(!log.get(i).getTimestamp().isBefore(log.get(i - 1).getTimestamp()),
                    "Seed activity must be chronological");
        }

        Project blueSky = fixture.project("Blue Sky Chapter 12");
        check(blueSky.getStage(StageType.REDRAW).getDoneCount() == 1,
                "Blue Sky should have one cleaner submission");
        check(fixture.project("Crimson Sky Ch. 9").isCompleted(),
                "Crimson Sky should be complete");
        check(fixture.project("Moonlit Path Ch. 2").getCurrentStage() == StageType.REDRAW,
                "Moonlit should start at Redraw");
    }

    private static void testUserCrud() {
        Fixture fixture = new Fixture();
        User admin = fixture.user("admin");

        User created = fixture.users.createUser(admin, "Test Artist", "test_artist",
                "secret1", "secret1", Role.CLEANER);
        check(fixture.users.authenticate("test_artist", "secret1").isPresent(),
                "New user should authenticate");
        check(created.isAdmin() == false, "Created user must not be admin");

        expectThrows(ValidationException.class, () -> fixture.users.createUser(admin,
                "Duplicate User", "test_artist", "secret1", "secret1", Role.QC),
                "Duplicate username must fail");

        fixture.users.updateUser(admin, created, "Test Artist Updated", Role.CLEANER,
                "newsecret", "newsecret");
        check(fixture.users.authenticate("test_artist", "secret1").isEmpty(),
                "Old password must stop working");
        check(fixture.users.authenticate("test_artist", "newsecret").isPresent(),
                "New password must work");
        check(created.getFullName().equals("Test Artist Updated"), "Full name should update");

        fixture.users.deleteUser(admin, created);
        check(fixture.users.findUser("test_artist").isEmpty(), "Deleted user must disappear");

        expectThrows(ValidationException.class,
                () -> fixture.users.deleteUser(admin, admin),
                "Admin account must be protected");
    }

    private static void testProjectCrud() {
        Fixture fixture = new Fixture();
        User admin = fixture.user("admin");
        LocalDate deadline = LocalDate.now().plusDays(12);
        ProjectDraft valid = new ProjectDraft("Test Chapter", "Test description", 12, deadline,
                "https://drive.google.com/shared",
                "https://drive.google.com/raw",
                "", "", "QC notes", "Extra notes");

        Project created = fixture.projects.createProject(admin, valid);
        check(created.getPageCount() == 12, "Page count should be stored");
        check(fixture.projects.getAllProjects().size() == 8, "Project should be added");

        expectThrows(ValidationException.class, () -> fixture.projects.createProject(admin,
                new ProjectDraft("Blue Sky Chapter 12", "", 20, deadline,
                        "https://drive.google.com/shared",
                        "https://drive.google.com/raw", "", "", "", "")),
                "Duplicate title must fail");

        expectThrows(ValidationException.class, () -> fixture.projects.createProject(admin,
                new ProjectDraft("Bad URL Test", "", 20, deadline, "not-a-url",
                        "https://drive.google.com/raw", "", "", "", "")),
                "Invalid URL must fail");

        expectThrows(ValidationException.class, () -> fixture.projects.createProject(admin,
                new ProjectDraft("Bad Pages Test", "", 0, deadline,
                        "https://drive.google.com/shared",
                        "https://drive.google.com/raw", "", "", "", "")),
                "Zero pages must fail");

        fixture.projects.updateProject(admin, created.getId(),
                new ProjectDraft("Test Chapter Renamed", "Updated", 14, deadline,
                        "https://drive.google.com/shared",
                        "https://drive.google.com/raw", "", "", "", ""));
        check(fixture.projects.requireProject(created.getId()).getTitle()
                .equals("Test Chapter Renamed"), "Project title should update");

        fixture.projects.deleteProject(admin, created.getId());
        check(fixture.projects.getAllProjects().size() == 7, "Project should be deleted");
    }

    private static void testFullWorkflow() {
        Fixture fixture = new Fixture();
        User admin = fixture.user("admin");
        User clean1 = fixture.user("clean1");
        User clean2 = fixture.user("clean2");
        User qc1 = fixture.user("qc1");
        User trans1 = fixture.user("trans1");
        Project project = fixture.project("Blue Sky Chapter 12");
        String id = project.getId();

        fixture.workflow.markUserDone(clean2, id, StageType.REDRAW);
        check(project.getStage(StageType.REDRAW).getStatus() == StageStatus.AWAITING_ADMIN,
                "All cleaner ticks should await admin");

        fixture.workflow.approveStage(admin, id, StageType.REDRAW);
        check(project.getStage(StageType.REDRAW).getStatus() == StageStatus.COMPLETED,
                "Redraw should complete");
        check(project.getStage(StageType.QC_REDRAW).getStatus() == StageStatus.UNASSIGNED,
                "QC Redraw should unlock unassigned");

        fixture.workflow.assignUsers(admin, id, StageType.QC_REDRAW,
                List.of(qc1.getUsername()));
        check(project.getStage(StageType.QC_REDRAW).getStatus() == StageStatus.IN_PROGRESS,
                "Assigned QC should be in progress");

        fixture.workflow.markUserDone(qc1, id, StageType.QC_REDRAW);
        fixture.workflow.approveStage(admin, id, StageType.QC_REDRAW);
        fixture.workflow.assignUsers(admin, id, StageType.TRANSLATE,
                List.of(trans1.getUsername()));
        fixture.workflow.markUserDone(trans1, id, StageType.TRANSLATE);
        fixture.workflow.approveStage(admin, id, StageType.TRANSLATE);
        fixture.workflow.assignUsers(admin, id, StageType.QC_TRANSLATE,
                List.of(qc1.getUsername()));
        fixture.workflow.markUserDone(qc1, id, StageType.QC_TRANSLATE);
        fixture.workflow.approveStage(admin, id, StageType.QC_TRANSLATE);

        check(project.getStage(StageType.FINAL_ADMIN).getStatus() == StageStatus.IN_PROGRESS,
                "Final admin check should be in progress");
        check(project.getProgressPercent() == 80, "Four stages should be complete");

        fixture.workflow.approveStage(admin, id, StageType.FINAL_ADMIN);
        check(project.isCompleted(), "Project should be complete");
        check(project.getProgressPercent() == 100, "Project should be 100 percent");
        check(project.getStage(StageType.FINAL_ADMIN).getAdminDoneAt() != null,
                "Final admin completion time should be set");

        expectThrows(WorkflowException.class,
                () -> fixture.workflow.markUserDone(clean1, id, StageType.REDRAW),
                "Completed stage must reject user submissions");
    }

    private static void testReworkAndUndo() {
        Fixture fixture = new Fixture();
        User admin = fixture.user("admin");
        User qc1 = fixture.user("qc1");
        User trans1 = fixture.user("trans1");

        Project nightfall = fixture.project("Nightfall Vol. 3");
        StageState qcStage = nightfall.getStage(StageType.QC_REDRAW);
        check(qcStage.getStatus() == StageStatus.AWAITING_ADMIN,
                "Nightfall QC should await admin");

        fixture.workflow.requestRework(admin, nightfall.getId(), StageType.QC_REDRAW,
                "Page 14 tone still needs correction.");
        check(qcStage.getStatus() == StageStatus.IN_PROGRESS, "Rework should reopen stage");
        check(qcStage.getDoneCount() == 0, "Rework should clear submissions");
        check(qcStage.getNote().contains("Page 14"), "Rework note should be saved");
        check(qcStage.getAdminDoneAt() == null, "Rework should clear admin timestamp");

        fixture.workflow.markUserDone(qc1, nightfall.getId(), StageType.QC_REDRAW);
        check(qcStage.getStatus() == StageStatus.AWAITING_ADMIN,
                "Resubmission should await admin again");
        fixture.workflow.approveStage(admin, nightfall.getId(), StageType.QC_REDRAW);
        check(qcStage.getStatus() == StageStatus.COMPLETED, "Reworked stage should complete");

        Project sakura = fixture.project("Sakura Days Ch. 7");
        StageState translate = sakura.getStage(StageType.TRANSLATE);
        fixture.workflow.markUserDone(trans1, sakura.getId(), StageType.TRANSLATE);
        check(translate.getStatus() == StageStatus.AWAITING_ADMIN,
                "Translation should await admin");
        fixture.workflow.undoUserDone(trans1, sakura.getId(), StageType.TRANSLATE);
        check(translate.getStatus() == StageStatus.IN_PROGRESS,
                "Undo should return stage to progress");
        check(translate.getDoneCount() == 0, "Undo should clear the tick");
    }

    private static void testWorkflowGuards() {
        Fixture fixture = new Fixture();
        User admin = fixture.user("admin");
        User clean1 = fixture.user("clean1");
        User qc1 = fixture.user("qc1");
        Project blueSky = fixture.project("Blue Sky Chapter 12");
        Project moonlit = fixture.project("Moonlit Path Ch. 2");

        expectThrows(WorkflowException.class, () -> fixture.workflow.assignUsers(admin,
                blueSky.getId(), StageType.QC_REDRAW, List.of(qc1.getUsername())),
                "Locked stages must reject assignment");

        expectThrows(WorkflowException.class, () -> fixture.workflow.assignUsers(admin,
                moonlit.getId(), StageType.REDRAW, List.of(qc1.getUsername())),
                "Wrong-role users must be rejected");

        expectThrows(WorkflowException.class, () -> fixture.workflow.markUserDone(clean1,
                blueSky.getId(), StageType.QC_REDRAW),
                "Unassigned users must not submit");

        expectThrows(WorkflowException.class, () -> fixture.workflow.approveStage(clean1,
                blueSky.getId(), StageType.REDRAW),
                "Only the administrator can approve");
    }

    private static void testSearchAndSort() {
        Fixture fixture = new Fixture();
        List<Project> projects = fixture.projects.getAllProjects();

        SortService.SortResult<Project> sorted = SortService.mergeSort(projects,
                SortService.titleComparator());
        check(sorted.sorted().size() == projects.size(), "Sort must keep all projects");
        check(sorted.comparisons() > 0, "Merge sort should count comparisons");
        for (int i = 1; i < sorted.sorted().size(); i++) {
            check(String.CASE_INSENSITIVE_ORDER.compare(
                    sorted.sorted().get(i - 1).getTitle(),
                    sorted.sorted().get(i).getTitle()) <= 0,
                    "Projects must be sorted by title");
        }

        SearchService.BinaryResult byTitle = SearchService.binarySearchByTitle(
                projects, "Sakura Days Ch. 7");
        check(byTitle.matches().size() == 1, "Exact title binary search should find one");
        check(byTitle.matches().get(0).getTitle().equals("Sakura Days Ch. 7"),
                "Binary search result should match");
        check(byTitle.comparisons() > 0, "Binary search should count comparisons");

        LocalDate deadline = fixture.project("Sakura Days Ch. 7").getDeadline();
        SearchService.BinaryResult byDeadline = SearchService.binarySearchByDeadline(
                projects, deadline);
        check(byDeadline.matches().stream()
                        .anyMatch(project -> project.getTitle().equals("Sakura Days Ch. 7")),
                "Deadline binary search should find Sakura");

        SearchService.LinearResult linear = SearchService.linearSearch(projects, "clean1",
                SearchService.Field.ASSIGNEE);
        check(!linear.matches().isEmpty(), "Linear assignee search should find projects");
        check(linear.comparisons() == projects.size(), "Linear search scans every project");

        SearchService.LinearResult overdue = SearchService.linearSearch(projects, "Overdue",
                SearchService.Field.ALL);
        check(overdue.matches().isEmpty(), "Due status text is not part of project fields");
    }

    private static void testStructures() {
        Fixture fixture = new Fixture();
        List<Project> projects = fixture.projects.getAllProjects();

        RecentProjectsQueue recent = new RecentProjectsQueue(2);
        for (Project project : projects) {
            recent.enqueue(project);
        }
        check(recent.size() == 2, "Recent queue must respect capacity");
        check(recent.newestFirst().get(0) == projects.get(projects.size() - 1),
                "Newest project should be first");

        PendingApprovalsQueue approvals = new PendingApprovalsQueue();
        approvals.enqueue(new ApprovalItem("P1", "One", StageType.QC_REDRAW,
                List.of("qc1"), 1, java.time.LocalDateTime.now().minusHours(2)));
        approvals.enqueue(new ApprovalItem("P2", "Two", StageType.QC_TRANSLATE,
                List.of("qc2"), 1, java.time.LocalDateTime.now().minusHours(1)));
        check(approvals.size() == 2, "Approval queue size should be two");
        check(approvals.snapshot().get(0).projectId().equals("P1"),
                "Approval queue should be FIFO");

        ActivityStack stack = new ActivityStack();
        stack.rebuild(fixture.data.getActivityLog());
        List<Activity> newest = stack.newestFirst(3);
        check(newest.size() == 3, "Activity stack should return requested limit");
        check(!newest.get(0).getTimestamp().isBefore(newest.get(1).getTimestamp()),
                "Activity stack should return newest first");
        check(newest.get(0).getTimestamp().equals(
                        fixture.data.getActivityLog().get(fixture.data.getActivityLog().size() - 1)
                                .getTimestamp()),
                "Activity stack top should be latest event");
    }

    private static void testDashboard() {
        Fixture fixture = new Fixture();
        DashboardService.DashboardData dashboard = fixture.dashboard.getDashboardData();
        check(dashboard.totalProjects() == 7, "Dashboard should total 7 projects");
        check(dashboard.completedProjects() >= 1, "Dashboard should see completed work");
        check(dashboard.awaitingApprovals() == 2, "Two seeded stages should await admin");
        check(dashboard.pendingApprovals().size() == 2, "Approval list should match count");
        check(dashboard.recentProjects().size() == 5, "Dashboard should show five recent projects");
        check(!dashboard.recentActivity().isEmpty(), "Dashboard should show activity");
        check(dashboard.stageCounts().size() == StageType.values().length,
                "Dashboard should include all stages");
        check(dashboard.activeUsers() == 5, "Five general users should be active");

        List<DashboardService.TaskInfo> tasks = fixture.dashboard.getTasksForUser("clean1");
        check(!tasks.isEmpty(), "Cleaner should have tasks");
        for (int i = 1; i < tasks.size(); i++) {
            LocalDate first = tasks.get(i - 1).project().getDeadline();
            LocalDate second = tasks.get(i).project().getDeadline();
            check(first == null || second == null || !first.isAfter(second),
                    "User tasks should be sorted by deadline");
        }
        check(!fixture.dashboard.getRecentActivityForUser("clean1", 5).isEmpty(),
                "User activity stream should contain relevant events");
    }

    private static void testPersistence() {
        Fixture fixture = new Fixture();
        Path directory = null;
        try {
            directory = Files.createTempDirectory("mangaflow-test");
            PersistenceService persistence = new PersistenceService(directory);
            check(!persistence.dataExists(), "Fresh data directory should be empty");
            persistence.save(fixture.data);
            check(persistence.dataExists(), "Data file should exist after save");
            persistence.save(fixture.data);
            check(persistence.backupExists(), "Second save should create a backup");

            AppData loaded = persistence.load();
            check(loaded.getUsers().size() == fixture.data.getUsers().size(),
                    "Loaded users should match");
            check(loaded.getProjects().size() == fixture.data.getProjects().size(),
                    "Loaded projects should match");
            check(loaded.findProject(fixture.project("Blue Sky Chapter 12").getId())
                    .isPresent(), "Loaded project IDs should be preserved");
        } catch (IOException e) {
            throw new AssertionError("Persistence test IO failure: " + e.getMessage(), e);
        } finally {
            deleteRecursively(directory);
        }
    }

    private static void testCredentialExport() {
        Fixture fixture = new Fixture();
        Path directory = null;
        try {
            directory = Files.createTempDirectory("mangaflow-credentials");
            Path exportFile = directory.resolve("login-details.txt");
            CredentialExportService export = new CredentialExportService(exportFile);
            export.fillMissing(SeedDataService.defaultDemoPasswords());
            export.export(fixture.data.getUsers());
            check(Files.exists(exportFile), "Credential export file should exist");
            String content = Files.readString(exportFile);
            check(content.contains("admin | admin123"), "Admin credentials should be exported");
            check(content.contains("clean1 | clean123"), "Cleaner credentials should be exported");
            check(content.contains("WARNING"), "Credential export should carry a warning");

            export.removeUser("clean2");
            export.export(fixture.data.getUsers());
            String updated = Files.readString(exportFile);
            check(!updated.contains("clean2 | clean123"),
                    "Removed user password should not remain");
            check(updated.contains("clean2 | " + CredentialExportService.NOT_RECORDED),
                    "Removed user should show as not recorded");
        } catch (IOException e) {
            throw new AssertionError("Credential test IO failure: " + e.getMessage(), e);
        } finally {
            deleteRecursively(directory);
        }
    }

    private static void testAppHome() {
        Path directory = null;
        String previousHome = System.getProperty(AppPaths.APP_HOME_PROPERTY);
        try {
            directory = Files.createTempDirectory("mangaflow-home");
            Path expectedHome = directory.toAbsolutePath().normalize();
            System.setProperty(AppPaths.APP_HOME_PROPERTY, expectedHome.toString());

            check(AppPaths.appHome().equals(expectedHome),
                    "Override should define the application home");
            check(AppPaths.dataDir().equals(expectedHome.resolve("data")),
                    "Data directory should sit under the application home");
            check(AppPaths.loginDetailsFile().equals(expectedHome.resolve("login-details.txt")),
                    "Credential export should sit under the application home");

            System.clearProperty(AppPaths.APP_HOME_PROPERTY);
            Path defaultHome = Path.of(System.getProperty("user.home"), ".mangaflow")
                    .toAbsolutePath().normalize();
            check(AppPaths.appHome().equals(defaultHome),
                    "Without an override, data should default to the user home");

            AppContext context = AppContext.bootstrap(expectedHome);
            check(Files.exists(context.getDataFile()),
                    "Bootstrap should create the database in the application home");
            check(Files.exists(context.getLoginDetailsFile()),
                    "Bootstrap should create credentials in the application home");
            check(context.getDataFile().startsWith(expectedHome),
                    "Runtime data must not depend on the launch directory");
            check(context.getLoginDetailsFile().startsWith(expectedHome),
                    "Credential export must not depend on the launch directory");
            check(context.getData().getUsers().size() == 6,
                    "Bootstrap should load the six demo users");

            AppContext reloaded = AppContext.bootstrap(expectedHome);
            check(reloaded.getData().getProjects().size() == 7,
                    "Bootstrap should reload the existing database");
        } catch (IOException e) {
            throw new AssertionError("App home test IO failure: " + e.getMessage(), e);
        } finally {
            if (previousHome == null) {
                System.clearProperty(AppPaths.APP_HOME_PROPERTY);
            } else {
                System.setProperty(AppPaths.APP_HOME_PROPERTY, previousHome);
            }
            deleteRecursively(directory);
        }
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable error) {
            failed++;
            System.out.println("[FAIL] " + name + " - " + error.getMessage());
            error.printStackTrace(System.out);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void expectThrows(Class<? extends Throwable> expected, Runnable action,
                                     String message) {
        try {
            action.run();
        } catch (Throwable error) {
            if (expected.isInstance(error)) {
                return;
            }
            throw new AssertionError(message + " (got " + error.getClass().getSimpleName()
                    + ": " + error.getMessage() + ")");
        }
        throw new AssertionError(message + " (no exception thrown)");
    }

    private static void deleteRecursively(Path directory) {
        if (directory == null) {
            return;
        }
        try (Stream<Path> paths = Files.walk(directory)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }

    private static final class Fixture {
        final AppData data = SeedDataService.createSeedData();
        final ActivityService activity = new ActivityService(data);
        final ValidationService validation = new ValidationService(data);
        final UserService users = new UserService(data, activity, validation);
        final ProjectService projects = new ProjectService(data, activity, validation);
        final WorkflowService workflow = new WorkflowService(data, activity);
        final DashboardService dashboard = new DashboardService(data);

        User user(String username) {
            Optional<User> user = data.findUser(username);
            check(user.isPresent(), "Missing seed user: " + username);
            return user.get();
        }

        Project project(String title) {
            for (Project project : data.getProjects()) {
                if (project.getTitle().equals(title)) {
                    return project;
                }
            }
            throw new AssertionError("Missing seed project: " + title);
        }
    }
}
