package com.mangaflow.view.admin;

import com.mangaflow.controller.AdminController;
import com.mangaflow.controller.AppContext;
import com.mangaflow.model.Activity;
import com.mangaflow.model.Project;
import com.mangaflow.model.StageType;
import com.mangaflow.model.User;
import com.mangaflow.service.DashboardService;
import com.mangaflow.service.structures.ApprovalItem;
import com.mangaflow.view.MainFrame;
import com.mangaflow.view.UiTheme;
import com.mangaflow.view.components.AvatarLabel;
import com.mangaflow.view.components.PrimaryButton;
import com.mangaflow.view.components.RoundedPanel;
import com.mangaflow.view.components.ScrollableColumnPanel;
import com.mangaflow.view.components.StatCard;
import com.mangaflow.view.components.WrappingTextArea;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Admin landing page summarising workload, recent projects, approvals and
 * workflow activity.
 */
public class AdminDashboardPanel extends JPanel {
    private final AppContext context;
    private final MainFrame mainFrame;
    private final AdminController admin;
    private final ScrollableColumnPanel content = new ScrollableColumnPanel();

    public AdminDashboardPanel(AppContext context, MainFrame mainFrame) {
        super(new BorderLayout());
        this.context = context;
        this.mainFrame = mainFrame;
        this.admin = context.getAdminController();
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
        JLabel title = UiTheme.titleLabel("Welcome back, " + greetingName(), 28);
        JLabel subtitle = UiTheme.mutedLabel("Production overview for "
                + LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy")));
        subtitle.setFont(UiTheme.font(12));
        text.add(title);
        text.add(Box.createVerticalStrut(5));
        text.add(subtitle);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        PrimaryButton openProjects = UiTheme.softButton("Open projects");
        openProjects.addActionListener(e -> mainFrame.showAdminProjects());
        PrimaryButton newProject = UiTheme.primaryButton("New project");
        newProject.addActionListener(e -> {
            ProjectFormDialog dialog = new ProjectFormDialog(
                    SwingUtilities.getWindowAncestor(this), context, null);
            dialog.setVisible(true);
            refresh();
        });
        actions.add(openProjects);
        actions.add(Box.createHorizontalStrut(9));
        actions.add(newProject);

        header.add(text, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private void refresh() {
        content.removeAll();
        DashboardService.DashboardData data = admin.getDashboardData();

        content.add(buildKpiRow(data));
        content.add(Box.createVerticalStrut(16));
        content.add(buildTwoColumn(buildRecentProjects(data), buildApprovals(data)));
        content.add(Box.createVerticalStrut(16));
        content.add(buildTwoColumn(buildPipeline(data), buildRecentActivity()));
        content.add(Box.createVerticalStrut(4));
        content.revalidate();
        content.repaint();
    }

    private JPanel buildKpiRow(DashboardService.DashboardData data) {
        JPanel row = new JPanel(new GridLayout(1, 5, 12, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 124));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(new StatCard("Active projects", String.valueOf(data.activeProjects()),
                data.completedProjects() + " completed", UiTheme.ACCENT));
        row.add(new StatCard("Awaiting admin", String.valueOf(data.awaitingApprovals()),
                "Needs your review", UiTheme.WARNING));
        row.add(new StatCard("Overdue", String.valueOf(data.overdueProjects()),
                "Past their deadline", UiTheme.DANGER));
        row.add(new StatCard("Completed", String.valueOf(data.completedThisMonth()),
                data.pagesCompletedThisMonth() + " pages this month", UiTheme.SUCCESS));
        row.add(new StatCard("Team members", String.valueOf(data.activeUsers()),
                "General users", new Color(0x9B51E0)));
        return row;
    }

    private JPanel buildTwoColumn(Component left, Component right) {
        JPanel row = new JPanel(new GridLayout(1, 2, 16, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 344));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(left);
        row.add(right);
        return row;
    }

    private JPanel buildRecentProjects(DashboardService.DashboardData data) {
        RoundedPanel card = card();
        card.setLayout(new BorderLayout(0, 8));
        JPanel header = cardHeader("Recently added books", "Newest work in the pipeline");
        PrimaryButton viewAll = smallLink("View all");
        viewAll.addActionListener(e -> mainFrame.showAdminProjects());
        header.add(viewAll, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        List<Project> projects = data.recentProjects();
        if (projects.isEmpty()) {
            card.add(UiTheme.emptyState("No projects yet", "Create a project to start the pipeline."),
                    BorderLayout.CENTER);
            return card;
        }

        JPanel track = new JPanel();
        track.setOpaque(false);
        track.setLayout(new BoxLayout(track, BoxLayout.X_AXIS));
        track.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
        for (Project project : projects) {
            track.add(buildRecentProjectCard(project));
            track.add(Box.createHorizontalStrut(10));
        }

        JScrollPane carousel = new JScrollPane(track);
        carousel.setBorder(null);
        carousel.setOpaque(false);
        carousel.getViewport().setOpaque(false);
        carousel.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        carousel.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        carousel.getHorizontalScrollBar().setUnitIncrement(210);
        carousel.setPreferredSize(new Dimension(400, 228));
        card.add(carousel, BorderLayout.CENTER);
        card.add(buildCarouselControls(carousel, projects.size()), BorderLayout.SOUTH);
        return card;
    }

    private RoundedPanel buildRecentProjectCard(Project project) {
        RoundedPanel projectCard = new RoundedPanel(UiTheme.BACKGROUND, 12);
        projectCard.setBorderColor(UiTheme.BORDER);
        projectCard.setLayout(new BorderLayout(0, 6));
        projectCard.setBorder(BorderFactory.createEmptyBorder(11, 12, 10, 12));
        projectCard.setPreferredSize(new Dimension(188, 214));
        projectCard.setMinimumSize(new Dimension(188, 214));
        projectCard.setMaximumSize(new Dimension(188, 214));
        projectCard.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        WrappingTextArea title = UiTheme.wrapLabel(project.getTitle(), 12, Font.BOLD);
        projectCard.add(title, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        WrappingTextArea stage = UiTheme.wrapLabel(project.getCurrentStage().getDisplayName()
                + "  |  " + project.getPageCount() + " pages", 10, Font.PLAIN, UiTheme.MUTED);
        String dueText = UiTheme.deadlineStatus(project);
        JLabel due = new JLabel(dueText);
        due.setFont(UiTheme.font(10, Font.BOLD));
        due.setForeground(UiTheme.statusColors(dueText)[1]);
        JProgressBar progress = new JProgressBar(0, 100);
        progress.setValue(project.getProgressPercent());
        progress.setBorderPainted(false);
        progress.setBackground(UiTheme.SOFT_NEUTRAL);
        progress.setForeground(UiTheme.ACCENT);
        progress.setMaximumSize(new Dimension(Integer.MAX_VALUE, 7));
        WrappingTextArea progressText = UiTheme.wrapLabel(project.getProgressPercent()
                + "% complete  |  due " + UiTheme.formatDate(project.getDeadline()),
                9, Font.PLAIN, UiTheme.MUTED);
        body.add(stage);
        body.add(Box.createVerticalStrut(5));
        body.add(due);
        body.add(Box.createVerticalStrut(8));
        body.add(progress);
        body.add(Box.createVerticalStrut(5));
        body.add(progressText);
        UiTheme.alignLeftChildren(body);
        projectCard.add(body, BorderLayout.CENTER);

        PrimaryButton open = UiTheme.softButton("Open");
        open.setFont(UiTheme.font(10, Font.BOLD));
        open.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        open.setAlignmentX(Component.LEFT_ALIGNMENT);
        open.addActionListener(e -> openProject(project.getId()));
        projectCard.add(open, BorderLayout.SOUTH);

        projectCard.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openProject(project.getId());
                }
            }
        });
        return projectCard;
    }

    private JPanel buildCarouselControls(JScrollPane carousel, int count) {
        JPanel controls = new JPanel(new BorderLayout());
        controls.setOpaque(false);
        JLabel hint = UiTheme.mutedLabel(count + (count == 1 ? " newest project" : " newest projects")
                + "  |  use arrows to browse");
        hint.setFont(UiTheme.font(9));
        controls.add(hint, BorderLayout.WEST);

        JPanel arrows = new JPanel();
        arrows.setOpaque(false);
        arrows.setLayout(new BoxLayout(arrows, BoxLayout.X_AXIS));
        PrimaryButton previous = carouselButton("\u2039");
        PrimaryButton next = carouselButton("\u203a");
        JScrollBar bar = carousel.getHorizontalScrollBar();
        previous.addActionListener(e -> scrollCarousel(bar, -1));
        next.addActionListener(e -> scrollCarousel(bar, 1));
        bar.addAdjustmentListener(e -> updateCarouselButtons(bar, previous, next));
        arrows.add(previous);
        arrows.add(Box.createHorizontalStrut(6));
        arrows.add(next);
        controls.add(arrows, BorderLayout.EAST);
        SwingUtilities.invokeLater(() -> updateCarouselButtons(bar, previous, next));
        return controls;
    }

    private PrimaryButton carouselButton(String text) {
        PrimaryButton button = new PrimaryButton(text, UiTheme.SOFT_NEUTRAL, UiTheme.TEXT);
        button.setFont(UiTheme.font(15, Font.BOLD));
        button.setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
        button.setMaximumSize(new Dimension(38, 25));
        button.setPreferredSize(new Dimension(38, 25));
        return button;
    }

    private void scrollCarousel(JScrollBar bar, int direction) {
        bar.setValue(bar.getValue() + direction * 200);
    }

    private void updateCarouselButtons(JScrollBar bar, PrimaryButton previous, PrimaryButton next) {
        previous.setEnabled(bar.getValue() > bar.getMinimum());
        next.setEnabled(bar.getValue() < bar.getMaximum() - bar.getVisibleAmount());
    }

    private JPanel buildApprovals(DashboardService.DashboardData data) {
        RoundedPanel card = card();
        card.setLayout(new BorderLayout(0, 10));
        JPanel header = cardHeader("Pending approvals", data.awaitingApprovals()
                + " stage(s) waiting for admin");
        card.add(header, BorderLayout.NORTH);

        JPanel list = new ScrollableColumnPanel();
        list.setOpaque(false);
        List<ApprovalItem> approvals = data.pendingApprovals();
        if (approvals.isEmpty()) {
            list.add(UiTheme.emptyState("All caught up", "No stage is waiting for approval."));
        } else {
            for (ApprovalItem item : approvals) {
                list.add(buildApprovalRow(item));
                list.add(Box.createVerticalStrut(8));
            }
        }
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildApprovalRow(ApprovalItem item) {
        RoundedPanel row = new RoundedPanel(UiTheme.SOFT_NEUTRAL, 10);
        row.setLayout(new BorderLayout(10, 0));
        row.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 10));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        WrappingTextArea title = UiTheme.wrapLabel(item.projectTitle(), 12, Font.BOLD);
        WrappingTextArea meta = UiTheme.wrapLabel(item.stage().getDisplayName() + "  |  "
                + item.teamText() + "  |  " + UiTheme.formatDateTime(item.submittedAt()),
                10, Font.PLAIN, UiTheme.MUTED);
        text.add(title);
        text.add(Box.createVerticalStrut(3));
        text.add(meta);

        PrimaryButton review = UiTheme.softButton("Review");
        review.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        review.addActionListener(e -> openProject(item.projectId()));

        row.add(text, BorderLayout.CENTER);
        row.add(review, BorderLayout.EAST);
        return row;
    }

    private JPanel buildPipeline(DashboardService.DashboardData data) {
        RoundedPanel card = card();
        card.setLayout(new BorderLayout(0, 10));
        card.add(cardHeader("Workflow pipeline", "Active projects by current stage"),
                BorderLayout.NORTH);

        JPanel bars = new JPanel();
        bars.setOpaque(false);
        bars.setLayout(new BoxLayout(bars, BoxLayout.Y_AXIS));
        int max = 1;
        for (Integer count : data.stageCounts().values()) {
            max = Math.max(max, count);
        }
        for (StageType type : StageType.values()) {
            int count = data.stageCounts().getOrDefault(type, 0);
            bars.add(buildStageBar(type, count, max));
            bars.add(Box.createVerticalStrut(9));
        }
        WrappingTextArea completed = UiTheme.wrapLabel(data.completedProjects()
                + " project(s) fully completed  |  " + data.completedThisWeek()
                + " completed this week", 10, Font.PLAIN, UiTheme.MUTED);
        bars.add(Box.createVerticalStrut(2));
        bars.add(completed);

        card.add(bars, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildStageBar(StageType type, int count, int max) {
        JPanel row = new JPanel(new BorderLayout(10, 4));
        row.setOpaque(false);
        JLabel label = new JLabel(type.getDisplayName());
        label.setFont(UiTheme.font(11));
        label.setForeground(UiTheme.TEXT);
        label.setPreferredSize(new Dimension(126, 18));

        JProgressBar bar = new JProgressBar(0, max);
        bar.setValue(count);
        bar.setBorderPainted(false);
        bar.setBackground(UiTheme.SOFT_NEUTRAL);
        bar.setForeground(type == StageType.FINAL_ADMIN ? UiTheme.SUCCESS : UiTheme.ACCENT);
        bar.setPreferredSize(new Dimension(100, 9));

        JLabel value = new JLabel(String.valueOf(count));
        value.setFont(UiTheme.font(11, Font.BOLD));
        value.setForeground(UiTheme.MUTED);
        value.setPreferredSize(new Dimension(20, 18));

        row.add(label, BorderLayout.WEST);
        row.add(bar, BorderLayout.CENTER);
        row.add(value, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        return row;
    }

    private JPanel buildRecentActivity() {
        RoundedPanel card = card();
        card.setLayout(new BorderLayout(0, 10));
        card.add(cardHeader("Recent activity", "Latest actions across all projects"),
                BorderLayout.NORTH);

        JPanel list = new ScrollableColumnPanel();
        list.setOpaque(false);
        List<Activity> activities = admin.getDashboardData().recentActivity();
        if (activities.isEmpty()) {
            list.add(UiTheme.emptyState("No activity yet", "Workflow actions will appear here."));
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
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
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
        WrappingTextArea messageLabel = UiTheme.wrapLabel(activity.getMessage(), 11);
        WrappingTextArea meta = UiTheme.wrapLabel(activity.getType().getDisplayName() + "  |  "
                + UiTheme.formatDateTime(activity.getTimestamp()), 9, Font.PLAIN, UiTheme.MUTED);
        text.add(messageLabel);
        text.add(Box.createVerticalStrut(2));
        text.add(meta);
        row.add(text, BorderLayout.CENTER);
        return row;
    }

    private RoundedPanel card() {
        RoundedPanel card = new RoundedPanel(UiTheme.SURFACE, 16);
        card.setBorderColor(UiTheme.BORDER);
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        card.setPreferredSize(new Dimension(440, 330));
        return card;
    }

    private JPanel cardHeader(String title, String subtitle) {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(UiTheme.font(15, Font.BOLD));
        titleLabel.setForeground(UiTheme.TEXT);
        JLabel subtitleLabel = UiTheme.mutedLabel(subtitle);
        subtitleLabel.setFont(UiTheme.font(10));
        text.add(titleLabel);
        text.add(Box.createVerticalStrut(2));
        text.add(subtitleLabel);
        header.add(text, BorderLayout.WEST);
        return header;
    }

    private PrimaryButton smallLink(String text) {
        PrimaryButton button = new PrimaryButton(text, UiTheme.SOFT_ACCENT, UiTheme.ACCENT_DARK);
        button.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        button.setFont(UiTheme.font(11, Font.BOLD));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private void openProject(String projectId) {
        ProjectDetailDialog dialog = new ProjectDetailDialog(
                SwingUtilities.getWindowAncestor(this), context, projectId);
        dialog.setVisible(true);
        refresh();
    }

    private String greetingName() {
        User user = context.getCurrentUser();
        if (user == null) {
            return "Admin";
        }
        if (user.isAdmin()) {
            return "Admin";
        }
        String fullName = user.getFullName();
        return fullName == null || fullName.isBlank()
                ? user.getUsername()
                : fullName.trim().split("\\s+")[0];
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
