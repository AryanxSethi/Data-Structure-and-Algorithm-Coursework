package com.mangaflow.controller;

import com.mangaflow.model.AppData;
import com.mangaflow.model.User;
import com.mangaflow.service.ActivityService;
import com.mangaflow.service.CredentialExportService;
import com.mangaflow.service.DashboardService;
import com.mangaflow.service.PersistenceService;
import com.mangaflow.service.ProjectService;
import com.mangaflow.service.SeedDataService;
import com.mangaflow.service.UserService;
import com.mangaflow.service.ValidationService;
import com.mangaflow.service.WorkflowService;
import com.mangaflow.util.AppPaths;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Wires the application services and controllers around one loaded database.
 *
 * <p>The context also owns the central save operation, ensuring that both the
 * binary database and the human-readable credential export are updated
 * together. Passwords are only stored as salted hashes in the database.</p>
 */
public class AppContext {
    private final PersistenceService persistenceService;
    private final CredentialExportService credentialExportService;
    private final AppData data;
    private final ActivityService activityService;
    private final ValidationService validationService;
    private final UserService userService;
    private final ProjectService projectService;
    private final WorkflowService workflowService;
    private final DashboardService dashboardService;
    private final AuthController authController;
    private final AdminController adminController;
    private final UserTaskController userTaskController;
    private User currentUser;

    private AppContext(PersistenceService persistenceService,
                       CredentialExportService credentialExportService,
                       AppData data) {
        this.persistenceService = persistenceService;
        this.credentialExportService = credentialExportService;
        this.data = data;
        this.activityService = new ActivityService(data);
        this.validationService = new ValidationService(data);
        this.userService = new UserService(data, activityService, validationService);
        this.projectService = new ProjectService(data, activityService, validationService);
        this.workflowService = new WorkflowService(data, activityService);
        this.dashboardService = new DashboardService(data);
        this.authController = new AuthController(this);
        this.adminController = new AdminController(this);
        this.userTaskController = new UserTaskController(this);
    }

    /**
     * Loads the database from the default application data folder, creating
     * the demo database on first launch.
     *
     * @return a fully wired application context
     */
    public static AppContext bootstrap() {
        return bootstrap(AppPaths.appHome(), false);
    }

    /**
     * Replaces the default database with fresh demo data, retaining a
     * quarantined copy of any corrupt file.
     *
     * @return a fully wired application context
     */
    public static AppContext bootstrapFresh() {
        return bootstrap(AppPaths.appHome(), true);
    }

    /**
     * Loads or creates data in an explicit application home.
     *
     * <p>This overload keeps automated tests and diagnostic tools away from
     * the user's real application data.</p>
     *
     * @param appHome application home directory
     * @return a fully wired application context
     */
    public static AppContext bootstrap(Path appHome) {
        return bootstrap(appHome, false);
    }

    /**
     * Replaces the database in an explicit application home with fresh demo
     * data.
     *
     * @param appHome application home directory
     * @return a fully wired application context
     */
    public static AppContext bootstrapFresh(Path appHome) {
        return bootstrap(appHome, true);
    }

    private static AppContext bootstrap(Path appHome, boolean fresh) {
        Objects.requireNonNull(appHome, "appHome");
        PersistenceService persistence = new PersistenceService(AppPaths.dataDir(appHome));
        CredentialExportService credentials =
                new CredentialExportService(AppPaths.loginDetailsFile(appHome));
        credentials.loadExisting();

        AppData data;
        if (fresh) {
            persistence.quarantineCorruptData();
            data = SeedDataService.createSeedData();
            persistence.save(data);
        } else if (persistence.dataExists()) {
            data = persistence.load();
        } else {
            data = SeedDataService.createSeedData();
            persistence.save(data);
        }
        credentials.fillMissing(SeedDataService.defaultDemoPasswords());
        credentials.export(data.getUsers());
        return new AppContext(persistence, credentials, data);
    }

    public void save() {
        persistenceService.save(data);
        credentialExportService.export(data.getUsers());
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;
    }

    public Path getDataFile() {
        return persistenceService.getDataFile();
    }

    public Path getLoginDetailsFile() {
        return credentialExportService.getExportPath();
    }

    public ActivityService getActivityService() {
        return activityService;
    }

    public ValidationService getValidationService() {
        return validationService;
    }

    public UserService getUserService() {
        return userService;
    }

    public ProjectService getProjectService() {
        return projectService;
    }

    public WorkflowService getWorkflowService() {
        return workflowService;
    }

    public DashboardService getDashboardService() {
        return dashboardService;
    }

    public CredentialExportService getCredentialExportService() {
        return credentialExportService;
    }

    public AuthController getAuthController() {
        return authController;
    }

    public AdminController getAdminController() {
        return adminController;
    }

    public UserTaskController getUserTaskController() {
        return userTaskController;
    }

    public AppData getData() {
        return data;
    }
}
