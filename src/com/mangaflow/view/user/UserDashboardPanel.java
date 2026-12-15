package com.mangaflow.view.user;

import com.mangaflow.controller.AppContext;
import com.mangaflow.model.Activity;
import com.mangaflow.model.StageStatus;
import com.mangaflow.model.StageType;
import com.mangaflow.model.User;
import com.mangaflow.service.DashboardService;
import com.mangaflow.view.MainFrame;
import com.mangaflow.view.UiTheme;
import com.mangaflow.view.components.AvatarLabel;
import com.mangaflow.view.components.PrimaryButton;
import com.mangaflow.view.components.RoundedPanel;
import com.mangaflow.view.components.ScrollableColumnPanel;
import com.mangaflow.view.components.StatCard;
import com.mangaflow.view.components.StatusBadgeRenderer;
import com.mangaflow.view.components.WrappingTextArea;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * General-user landing page with KPI counts, the current task queue, recent
 * project activity and a workflow guide.
 */
public class UserDashboardPanel extends JPanel {
    private final AppContext context;
    private final MainFrame mainFrame;
    private final DashboardService dashboard;
    private final User currentUser;
    private final ScrollableColumnPanel content = new ScrollableColumnPanel();

    public UserDashboardPanel(AppContext context, MainFrame mainFrame) {
        super(new BorderLayout());
        this.context = context;
        this.mainFrame = mainFrame;
        this.dashboard = context.getDashboardService();
        this.currentUser = context.getCurrentUser();
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(22, 28, 24, 28));

        add(buildHeader(), BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);
        refresh();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        String firstName = currentUser.getFullName().split("\\s+")[0];
        WrappingTextArea title = UiTheme.wrapLabel("Hello, " + firstName, 28, Font.BOLD);
        JLabel subtitle = UiTheme.mutedLabel(
                LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy"))
                        + "  |  Here is what needs your attention.");
        subtitle.setFont(UiTheme.font(12));
        text.add(title);
        text.add(Box.createVerticalStrut(5));
        text.add(subtitle);

        PrimaryButton tasks = UiTheme.primaryButton("My tasks");
        tasks.addActionListener(e -> mainFrame.showUserTasks());
        header.add(text, BorderLayout.CENTER);
        header.add(tasks, BorderLayout.EAST);
        return header;
    }

    private void refresh() {
        content.removeAll();
        List<DashboardService.TaskInfo> tasks = dashboard.getTasksForUser(currentUser.getUsername());

        int open = 0;
        int awaiting = 0;
        int completed = 0;
        int overdue = 0;
        for (DashboardService.TaskInfo task : tasks) {
            StageStatus status = task.stage().getStatus();
            if (status == StageStatus.IN_PROGRESS) {
                open++;
            } else if (status == StageStatus.AWAITING_ADMIN) {
                awaiting++;
            } else if (status == StageStatus.COMPLETED) {
                completed++;
            }
            if (status != StageStatus.COMPLETED && task.project().isOverdue()) {
                overdue++;
            }
        }

        content.add(buildKpiRow(open, awaiting, completed, overdue));
        content.add(Box.createVerticalStrut(16));
        content.add(buildTasksCard(tasks));
        content.add(Box.createVerticalStrut(16));
        content.add(buildBottomRow());
        content.add(Box.createVerticalStrut(4));
        content.revalidate();
        content.repaint();
    }

    private JPanel buildKpiRow(int open, int awaiting, int completed, int overdue) {
        JPanel row = new JPanel(new GridLayout(1, 4, 14, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 124));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(new StatCard("Open tasks", String.valueOf(open),
                "Ready for your work", UiTheme.ACCENT));
        row.add(new StatCard("Awaiting admin", String.valueOf(awaiting),
                "Submitted for approval", UiTheme.WARNING));
        row.add(new StatCard("Completed stages", String.valueOf(completed),
                "Signed off", UiTheme.SUCCESS));
        row.add(new StatCard("Overdue tasks", String.valueOf(overdue),
                "Need attention", UiTheme.DANGER));
        return row;
    }

    private JPanel buildTasksCard(List<DashboardService.TaskInfo> tasks) {
        RoundedPanel card = new RoundedPanel(UiTheme.SURFACE, 16);
        card.setBorderColor(UiTheme.BORDER);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 332));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setPreferredSize(new Dimension(800, 330));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = UiTheme.titleLabel("Your task queue", 15);
        JLabel subtitle = UiTheme.mutedLabel(tasks.isEmpty()
                ? "Nothing assigned at the moment."
                : "Sorted by the nearest project deadline.");
        subtitle.setFont(UiTheme.font(10));
        text.add(title);
        text.add(Box.createVerticalStrut(2));
        text.add(subtitle);
        PrimaryButton viewAll = UiTheme.softButton("View all tasks");
        viewAll.addActionListener(e -> mainFrame.showUserTasks());
        header.add(text, BorderLayout.WEST);
        header.add(viewAll, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        if (tasks.isEmpty()) {
            card.add(UiTheme.emptyState("No tasks yet",
                    "Your administrator will assign you to a workflow stage."),
                    BorderLayout.CENTER);
            return card;
        }

        String[] columns = {"Project", "Stage", "Deadline", "Due", "My status", "Team"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        int count = Math.min(6, tasks.size());
        for (int i = 0; i < count; i++) {
            DashboardService.TaskInfo task = tasks.get(i);
            model.addRow(new Object[]{
                    task.project().getTitle(),
                    task.stage().getType().getDisplayName(),
                    UiTheme.formatDate(task.project().getDeadline()),
                    UiTheme.deadlineStatus(task.project()),
                    userStatus(task),
                    task.stage().getDoneCount() + " / "
                            + task.stage().getAssigneeUsernames().size()
            });
        }
        JTable table = new JTable(model);
        UiTheme.styleTable(table);
        table.getColumnModel().getColumn(3).setCellRenderer(new StatusBadgeRenderer());
        table.getColumnModel().getColumn(4).setCellRenderer(new StatusBadgeRenderer());
        table.getColumnModel().getColumn(0).setPreferredWidth(260);
        table.getColumnModel().getColumn(1).setPreferredWidth(140);
        table.getColumnModel().getColumn(2).setPreferredWidth(100);
        table.getColumnModel().getColumn(3).setPreferredWidth(90);
        table.getColumnModel().getColumn(4).setPreferredWidth(100);
        table.getColumnModel().getColumn(5).setPreferredWidth(60);
        UiTheme.rightAlignColumn(table, 5);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    DashboardService.TaskInfo task = tasks.get(table.getSelectedRow());
                    openTask(task);
                }
            }
        });
        card.add(UiTheme.tableScroll(table), BorderLayout.CENTER);
        return card;
    }

    private JPanel buildBottomRow() {
        JPanel row = new JPanel(new GridLayout(1, 2, 16, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 360));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(buildActivityCard());
        row.add(buildGuideCard());
        return row;
    }

    private JPanel buildActivityCard() {
        RoundedPanel card = new RoundedPanel(UiTheme.SURFACE, 16);
        card.setBorderColor(UiTheme.BORDER);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        card.setPreferredSize(new Dimension(400, 344));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel title = UiTheme.titleLabel("Recent activity", 15);
        JLabel subtitle = UiTheme.mutedLabel("Updates on your projects");
        subtitle.setFont(UiTheme.font(10));
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(subtitle);
        card.add(header, BorderLayout.NORTH);

        List<Activity> activities = dashboard.getRecentActivityForUser(
                currentUser.getUsername(), 6);
        JPanel list = new ScrollableColumnPanel();
        list.setOpaque(false);
        if (activities.isEmpty()) {
            list.add(UiTheme.emptyState("No activity yet",
                    "Workflow updates on your projects appear here."));
        } else {
            for (Activity activity : activities) {
                list.add(buildActivityRow(activity));
                list.add(Box.createVerticalStrut(9));
            }
        }
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildActivityRow(Activity activity) {
        JPanel row = new JPanel(new BorderLayout(9, 0));
        row.setOpaque(false);
        AvatarLabel avatar = new AvatarLabel(initials(activity.getActorName()),
                UiTheme.avatarColor(activity.getActorUsername()));
        row.add(avatar, BorderLayout.WEST);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        WrappingTextArea message = UiTheme.wrapLabel(activity.getMessage(), 10);
        WrappingTextArea meta = UiTheme.wrapLabel(
                UiTheme.formatDateTime(activity.getTimestamp()), 9, Font.PLAIN, UiTheme.MUTED);
        text.add(message);
        text.add(Box.createVerticalStrut(2));
        text.add(meta);
        row.add(text, BorderLayout.CENTER);
        return row;
    }

    private JPanel buildGuideCard() {
        RoundedPanel card = new RoundedPanel(UiTheme.SURFACE, 16);
        card.setBorderColor(UiTheme.BORDER);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        card.setPreferredSize(new Dimension(400, 344));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel title = UiTheme.titleLabel("How work flows", 15);
        JLabel subtitle = UiTheme.mutedLabel("Every chapter follows these five stages");
        subtitle.setFont(UiTheme.font(10));
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(subtitle);
        card.add(header, BorderLayout.NORTH);

        JPanel steps = new JPanel();
        steps.setOpaque(false);
        steps.setLayout(new BoxLayout(steps, BoxLayout.Y_AXIS));
        for (StageType type : StageType.values()) {
            JPanel row = new JPanel(new BorderLayout(9, 0));
            row.setOpaque(false);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            RoundedPanel number = new RoundedPanel(type == currentStageForRole()
                    ? UiTheme.SOFT_ACCENT : UiTheme.SOFT_NEUTRAL, 18);
            number.setLayout(new BorderLayout());
            number.setPreferredSize(new Dimension(24, 24));
            JLabel numberLabel = new JLabel(String.valueOf(type.getOrder()),
                    javax.swing.SwingConstants.CENTER);
            numberLabel.setFont(UiTheme.font(9, Font.BOLD));
            numberLabel.setForeground(type == currentStageForRole()
                    ? UiTheme.ACCENT_DARK : UiTheme.MUTED);
            number.add(numberLabel, BorderLayout.CENTER);

            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            JLabel name = new JLabel(type.getDisplayName());
            name.setFont(UiTheme.font(11, Font.BOLD));
            name.setForeground(UiTheme.TEXT);
            JLabel role = UiTheme.mutedLabel(type.getRequiredRole().getDisplayName());
            role.setFont(UiTheme.font(9));
            text.add(name);
            text.add(role);
            row.add(number, BorderLayout.WEST);
            row.add(text, BorderLayout.CENTER);
            steps.add(row);
            steps.add(Box.createVerticalStrut(7));
        }
        card.add(steps, BorderLayout.CENTER);
        return card;
    }

    private StageType currentStageForRole() {
        for (StageType type : StageType.values()) {
            if (type.getRequiredRole() == currentUser.getRole()) {
                return type;
            }
        }
        return StageType.FINAL_ADMIN;
    }

    private String userStatus(DashboardService.TaskInfo task) {
        if (task.stage().getStatus() == StageStatus.COMPLETED) {
            return "Completed";
        }
        if (task.stage().isUserDone(currentUser.getUsername())) {
            return "Submitted";
        }
        return "To do";
    }

    private void openTask(DashboardService.TaskInfo task) {
        UserTaskDialog dialog = new UserTaskDialog(
                SwingUtilities.getWindowAncestor(this), context,
                task.project().getId(), task.stage().getType());
        dialog.setVisible(true);
        refresh();
    }

    private static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    private static String escape(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
