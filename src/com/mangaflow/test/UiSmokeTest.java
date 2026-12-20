package com.mangaflow.test;

import com.mangaflow.controller.AppContext;
import com.mangaflow.model.Project;
import com.mangaflow.model.StageType;
import com.mangaflow.model.User;
import com.mangaflow.service.DashboardService;
import com.mangaflow.view.LoginFrame;
import com.mangaflow.view.MainFrame;
import com.mangaflow.view.UiTheme;
import com.mangaflow.view.admin.ActivityPanel;
import com.mangaflow.view.admin.AdminDashboardPanel;
import com.mangaflow.view.admin.AssignUsersDialog;
import com.mangaflow.view.admin.ProjectDetailDialog;
import com.mangaflow.view.admin.ProjectFormDialog;
import com.mangaflow.view.admin.ProjectsPanel;
import com.mangaflow.view.admin.UserFormDialog;
import com.mangaflow.view.admin.UsersPanel;
import com.mangaflow.view.components.AvatarLabel;
import com.mangaflow.view.components.PrimaryButton;
import com.mangaflow.view.components.StatusBadgeRenderer;
import com.mangaflow.view.components.WrappingTextArea;
import com.mangaflow.view.user.MyTasksPanel;
import com.mangaflow.view.user.UserDashboardPanel;
import com.mangaflow.view.user.UserTaskDialog;

import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

/**
 * Constructs the main frames and dialogs in a temporary data home to catch
 * layout or wiring failures without changing the user's real application data.
 */
public final class UiSmokeTest {
    private UiSmokeTest() {
    }

    public static void main(String[] args) throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("[SKIP] UI smoke test - no display available.");
            return;
        }
        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                runSmoke();
                System.out.println("[PASS] UI smoke test");
            } catch (Throwable error) {
                failure.set(error);
            }
        });
        if (failure.get() != null) {
            System.out.println("[FAIL] UI smoke test - " + failure.get().getMessage());
            failure.get().printStackTrace(System.out);
            System.exit(1);
        }
    }

    private static void runSmoke() {
        UiTheme.install();
        verifyLayoutHelpers();
        Path home = null;
        try {
            home = Files.createTempDirectory("mangaflow-ui-smoke");
            AppContext context = AppContext.bootstrap(home);

            LoginFrame login = new LoginFrame(context);
            login.dispose();

            context.getAuthController().login("admin", "admin123");
            MainFrame adminFrame = new MainFrame(context);
            AdminDashboardPanel dashboard = new AdminDashboardPanel(context, adminFrame);
            ProjectsPanel projects = new ProjectsPanel(context, adminFrame);
            UsersPanel users = new UsersPanel(context);
            ActivityPanel activity = new ActivityPanel(context);

            Project project = context.getAdminController().getAllProjects().get(0);
            ProjectDetailDialog detail = new ProjectDetailDialog(null, context, project.getId());
            AssignUsersDialog assign = new AssignUsersDialog(null, context, project.getId(),
                    StageType.REDRAW);
            ProjectFormDialog createProject = new ProjectFormDialog(null, context, null);
            ProjectFormDialog editProject = new ProjectFormDialog(null, context, project);
            UserFormDialog createUser = new UserFormDialog(null, context, null);
            User user = context.getUserService().findUser("clean1").orElseThrow();
            UserFormDialog editUser = new UserFormDialog(null, context, user);

            assign.dispose();
            detail.dispose();
            createProject.dispose();
            editProject.dispose();
            createUser.dispose();
            editUser.dispose();
            dashboard.removeAll();
            projects.removeAll();
            users.removeAll();
            activity.removeAll();
            adminFrame.dispose();

            context.getAuthController().logout();
            context.getAuthController().login("clean1", "clean123");
            MainFrame userFrame = new MainFrame(context);
            UserDashboardPanel userDashboard = new UserDashboardPanel(context, userFrame);
            MyTasksPanel tasksPanel = new MyTasksPanel(context);
            List<DashboardService.TaskInfo> tasks =
                    context.getDashboardService().getTasksForUser("clean1");
            if (tasks.isEmpty()) {
                throw new AssertionError("Cleaner should have at least one task");
            }
            DashboardService.TaskInfo task = tasks.get(0);
            UserTaskDialog taskDialog = new UserTaskDialog(null, context,
                    task.project().getId(), task.stage().getType());
            taskDialog.dispose();
            userDashboard.removeAll();
            tasksPanel.removeAll();
            userFrame.dispose();
            context.getAuthController().logout();
        } catch (IOException e) {
            throw new AssertionError("Could not create isolated smoke data: " + e.getMessage(), e);
        } finally {
            deleteRecursively(home);
        }
    }

    /**
     * Verifies the layout contracts that keep long text, table rows, avatars and
     * buttons from clipping when screens are resized.
     */
    private static void verifyLayoutHelpers() {
        String longTitle = "Chronicles of the Celestial Sword and the Forgotten Kingdom "
                + "of Endless Midnight Stars: Volume Twelve";

        JPanel holder = new JPanel(null);
        holder.setSize(260, 400);
        WrappingTextArea area = UiTheme.wrapLabel(longTitle, 12, Font.BOLD);
        holder.add(area);
        Dimension narrow = area.getPreferredSize();
        int lineHeight = area.getFontMetrics(area.getFont()).getHeight();
        if (narrow.width != 260 || narrow.height <= lineHeight) {
            throw new AssertionError("Wrapping label should fill its parent width and grow height: " + narrow);
        }
        if (area.getMaximumSize().height != narrow.height) {
            throw new AssertionError("Wrapping label maximum height should match its wrapped preferred height");
        }
        holder.setSize(520, 400);
        Dimension wide = area.getPreferredSize();
        if (wide.width != 520 || wide.height >= narrow.height) {
            throw new AssertionError("Wrapping label should use fewer lines in a wider parent: "
                    + narrow + " vs " + wide);
        }

        JTable table = UiTheme.table();
        DefaultTableModel model = new DefaultTableModel(new Object[]{"Project"}, 1);
        model.setValueAt(longTitle, 0, 0);
        table.setModel(model);
        table.getColumnModel().getColumn(0).setWidth(180);
        UiTheme.fitRowHeights(table);
        if (table.getRowHeight(0) <= 42) {
            throw new AssertionError("Long table cell should increase row height: " + table.getRowHeight(0));
        }

        AvatarLabel avatar = new AvatarLabel("AM", UiTheme.avatarColor("admin"));
        Dimension avatarSize = avatar.getPreferredSize();
        if (avatarSize.width != UiTheme.AVATAR_SIZE || avatarSize.height != UiTheme.AVATAR_SIZE
                || !avatar.getMinimumSize().equals(avatarSize) || !avatar.getMaximumSize().equals(avatarSize)) {
            throw new AssertionError("Avatar should keep the standard fixed square size: " + avatarSize);
        }

        PrimaryButton button = UiTheme.primaryButton("Open project");
        if (!button.getMinimumSize().equals(button.getPreferredSize())
                || button.getPreferredSize().height < button.getFontMetrics(button.getFont()).getHeight()) {
            throw new AssertionError("Button minimum size should preserve the full label height");
        }

        StatusBadgeRenderer badgeRenderer = new StatusBadgeRenderer();
        badgeRenderer.getTableCellRendererComponent(table, "Quality Checker", false, false, 0, 0);
        badgeRenderer.setSize(240, 42);
        badgeRenderer.doLayout();
        Component badge = badgeRenderer.getComponent(0);
        if (badge.getX() != badgeRenderer.getInsets().left) {
            throw new AssertionError("Status badge should align left inside its table cell: "
                    + badge.getX() + " vs inset " + badgeRenderer.getInsets().left);
        }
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
}
