package com.mangaflow.view.admin;

import com.mangaflow.controller.AdminController;
import com.mangaflow.controller.AppContext;
import com.mangaflow.model.Activity;
import com.mangaflow.model.Project;
import com.mangaflow.model.StageState;
import com.mangaflow.model.StageStatus;
import com.mangaflow.model.StageType;
import com.mangaflow.view.UiTheme;
import com.mangaflow.view.components.AvatarLabel;
import com.mangaflow.view.components.BadgeLabel;
import com.mangaflow.view.components.PrimaryButton;
import com.mangaflow.view.components.RoundedPanel;
import com.mangaflow.view.components.ScrollableColumnPanel;
import com.mangaflow.view.components.WrappingTextArea;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.net.URI;
import java.util.List;

/**
 * Modal dialog presenting a project's overview, links, notes, per-stage
 * workflow actions and its activity history.
 */
public class ProjectDetailDialog extends JDialog {
    private final AppContext context;
    private final AdminController admin;
    private final String projectId;
    private final JTabbedPane tabs = new JTabbedPane();

    public ProjectDetailDialog(Window owner, AppContext context, String projectId) {
        super(owner, "Project details", Dialog.ModalityType.APPLICATION_MODAL);
        this.context = context;
        this.admin = context.getAdminController();
        this.projectId = projectId;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(920, 680));
        setSize(1060, 790);
        setLocationRelativeTo(owner);
        getContentPane().setBackground(UiTheme.BACKGROUND);
        getContentPane().setLayout(new BorderLayout());
        tabs.setFont(UiTheme.font(13, Font.BOLD));
        tabs.setBackground(UiTheme.SURFACE);
        buildUi();
    }

    private void buildUi() {
        int selectedTab = tabs.getSelectedIndex();
        Project project = context.getProjectService().requireProject(projectId);
        setTitle("Project - " + project.getTitle());

        getContentPane().removeAll();
        tabs.removeAll();

        getContentPane().add(buildHeader(project), BorderLayout.NORTH);
        tabs.addTab("Overview", buildOverviewTab(project));
        tabs.addTab("Workflow", buildWorkflowTab(project));
        tabs.addTab("Activity", buildActivityTab(project));
        getContentPane().add(tabs, BorderLayout.CENTER);
        getContentPane().add(buildFooter(), BorderLayout.SOUTH);

        if (selectedTab >= 0 && selectedTab < tabs.getTabCount()) {
            tabs.setSelectedIndex(selectedTab);
        }
        getContentPane().revalidate();
        getContentPane().repaint();
    }

    private JPanel buildHeader(Project project) {
        JPanel header = new JPanel(new BorderLayout(18, 0));
        header.setBackground(UiTheme.BACKGROUND);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(20, 26, 16, 26)));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));

        WrappingTextArea title = UiTheme.wrapLabel(project.getTitle(), 25, Font.BOLD);
        JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        badges.setOpaque(false);
        Color[] projectColors = UiTheme.statusColors(project.getStatus().getDisplayName());
        badges.add(new BadgeLabel(project.getStatus().getDisplayName(),
                projectColors[0], projectColors[1]));
        Color[] deadlineColors = UiTheme.statusColors(UiTheme.deadlineStatus(project));
        badges.add(new BadgeLabel(UiTheme.deadlineStatus(project),
                deadlineColors[0], deadlineColors[1]));
        badges.add(new BadgeLabel(project.getPageCount() + " pages",
                UiTheme.SOFT_NEUTRAL, UiTheme.MUTED));

        WrappingTextArea meta = UiTheme.wrapLabel("Deadline "
                + UiTheme.formatDate(project.getDeadline())
                + "  |  Current stage: " + project.getCurrentStage().getDisplayName()
                + "  |  Created by " + admin.resolveUserName(project.getCreatedBy())
                + " on " + UiTheme.formatDateTime(project.getCreatedAt()),
                11, Font.PLAIN, UiTheme.MUTED);

        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        badges.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(title);
        text.add(Box.createVerticalStrut(7));
        text.add(badges);
        text.add(Box.createVerticalStrut(7));
        text.add(meta);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        PrimaryButton edit = UiTheme.softButton("Edit project");
        edit.addActionListener(e -> {
            ProjectFormDialog dialog = new ProjectFormDialog(this, context,
                    context.getProjectService().requireProject(projectId));
            dialog.setVisible(true);
            buildUi();
        });
        PrimaryButton delete = UiTheme.dangerButton("Delete");
        delete.addActionListener(e -> deleteProject());
        actions.add(edit);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(delete);

        header.add(text, BorderLayout.CENTER);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(UiTheme.SURFACE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(10, 24, 12, 24)));
        JLabel note = UiTheme.mutedLabel("Every workflow action is saved immediately.");
        note.setFont(UiTheme.font(10));
        PrimaryButton close = new PrimaryButton("Close", UiTheme.SOFT_NEUTRAL, UiTheme.TEXT);
        close.addActionListener(e -> dispose());
        footer.add(note, BorderLayout.WEST);
        footer.add(close, BorderLayout.EAST);
        return footer;
    }

    private JScrollPane buildOverviewTab(Project project) {
        ScrollableColumnPanel content = new ScrollableColumnPanel();
        content.setBorder(BorderFactory.createEmptyBorder(18, 22, 20, 22));
        content.add(buildDetailsCard(project));
        content.add(Box.createVerticalStrut(14));
        content.add(buildLinksCard(project));
        content.add(Box.createVerticalStrut(14));
        content.add(buildNotesCard(project));
        return tabScroll(content);
    }

    private JScrollPane buildWorkflowTab(Project project) {
        ScrollableColumnPanel content = new ScrollableColumnPanel();
        content.setBorder(BorderFactory.createEmptyBorder(16, 22, 20, 22));
        WrappingTextArea help = UiTheme.wrapLabel("Assign the responsible team members, then "
                + "approve each stage after every assigned user has submitted. "
                + "The final stage is admin-only.", 11, Font.PLAIN, UiTheme.MUTED);
        content.add(help);
        content.add(Box.createVerticalStrut(12));
        for (StageType type : StageType.values()) {
            content.add(buildStageCard(project, project.getStage(type)));
            content.add(Box.createVerticalStrut(11));
        }
        return tabScroll(content);
    }

    private JScrollPane buildActivityTab(Project project) {
        ScrollableColumnPanel content = new ScrollableColumnPanel();
        content.setBorder(BorderFactory.createEmptyBorder(16, 22, 20, 22));
        List<Activity> activities = admin.getProjectActivity(projectId);
        if (activities.isEmpty()) {
            content.add(UiTheme.emptyState("No project activity",
                    "Workflow and project changes will be recorded here."));
        } else {
            for (Activity activity : activities) {
                content.add(buildActivityRow(activity));
                content.add(Box.createVerticalStrut(9));
            }
        }
        return tabScroll(content);
    }

    private JScrollPane tabScroll(Component view) {
        JScrollPane scroll = new JScrollPane(view);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UiTheme.BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        return scroll;
    }

    private RoundedPanel buildDetailsCard(Project project) {
        RoundedPanel card = baseCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(cardHeader("Project details", "Key production information"));
        card.add(Box.createVerticalStrut(14));

        JPanel grid = new JPanel(new GridLayout(0, 2, 28, 12));
        grid.setOpaque(false);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        grid.add(detailBlock("Page count", String.valueOf(project.getPageCount())));
        grid.add(detailBlock("Deadline", UiTheme.formatDate(project.getDeadline())));
        grid.add(detailBlock("Current stage", project.getCurrentStage().getDisplayName()));
        grid.add(detailBlock("Workflow progress", project.getProgressPercent() + "% ("
                + project.getCompletedStageCount() + " of 5 stages)"));
        grid.add(detailBlock("Created", UiTheme.formatDateTime(project.getCreatedAt())));
        grid.add(detailBlock("Last updated", UiTheme.formatDateTime(project.getUpdatedAt())));
        card.add(grid);
        card.add(Box.createVerticalStrut(14));

        JProgressBar progress = new JProgressBar(0, 100);
        progress.setValue(project.getProgressPercent());
        progress.setBorderPainted(false);
        progress.setBackground(UiTheme.SOFT_NEUTRAL);
        progress.setForeground(project.isCompleted() ? UiTheme.SUCCESS : UiTheme.ACCENT);
        progress.setMaximumSize(new Dimension(Integer.MAX_VALUE, 9));
        progress.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(progress);
        return card;
    }

    private RoundedPanel buildLinksCard(Project project) {
        RoundedPanel card = baseCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(cardHeader("Workspace links", "Shared folders and production files"));
        card.add(Box.createVerticalStrut(13));
        card.add(linkRow("Shared drive", project.getSharedDriveUrl()));
        card.add(Box.createVerticalStrut(9));
        card.add(linkRow("Raw pages", project.getRawPagesUrl()));
        card.add(Box.createVerticalStrut(9));
        card.add(linkRow("Cleaned pages", project.getCleanedPagesUrl()));
        card.add(Box.createVerticalStrut(9));
        card.add(linkRow("Translated pages", project.getTranslatedPagesUrl()));
        return card;
    }

    private RoundedPanel buildNotesCard(Project project) {
        RoundedPanel card = baseCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(cardHeader("Notes", "Descriptions and quality control context"));
        card.add(Box.createVerticalStrut(12));
        card.add(noteBlock("Description", project.getDescription()));
        card.add(Box.createVerticalStrut(12));
        card.add(noteBlock("Quality check note", project.getQcNote()));
        card.add(Box.createVerticalStrut(12));
        card.add(noteBlock("Additional notes", project.getAdditionalNotes()));
        return card;
    }

    private RoundedPanel buildStageCard(Project project, StageState stage) {
        RoundedPanel card = baseCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setOpaque(false);
        top.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.X_AXIS));
        RoundedPanel number = new RoundedPanel(UiTheme.SOFT_ACCENT, 22);
        number.setLayout(new BorderLayout());
        number.setPreferredSize(new Dimension(30, 30));
        number.setMaximumSize(new Dimension(30, 30));
        JLabel numberLabel = new JLabel(String.valueOf(stage.getType().getOrder()),
                javax.swing.SwingConstants.CENTER);
        numberLabel.setFont(UiTheme.font(11, Font.BOLD));
        numberLabel.setForeground(UiTheme.ACCENT_DARK);
        number.add(numberLabel, BorderLayout.CENTER);

        JPanel nameBlock = new JPanel();
        nameBlock.setOpaque(false);
        nameBlock.setLayout(new BoxLayout(nameBlock, BoxLayout.Y_AXIS));
        JLabel stageName = new JLabel(stage.getType().getDisplayName());
        stageName.setFont(UiTheme.font(13, Font.BOLD));
        stageName.setForeground(UiTheme.TEXT);
        JLabel stageMeta = UiTheme.mutedLabel(stage.getType().isFinal()
                ? "Administrator sign-off"
                : stage.getType().getRequiredRole().getDisplayName() + " stage");
        stageMeta.setFont(UiTheme.font(10));
        nameBlock.add(stageName);
        nameBlock.add(Box.createVerticalStrut(2));
        nameBlock.add(stageMeta);

        left.add(number);
        left.add(Box.createHorizontalStrut(10));
        left.add(nameBlock);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        actions.setOpaque(false);
        Color[] statusColors = UiTheme.statusColors(stage.getStatus().getDisplayName());
        BadgeLabel statusBadge = new BadgeLabel(stage.getStatus().getDisplayName(),
                statusColors[0], statusColors[1]);
        actions.add(statusBadge);

        if (!stage.getType().isFinal()) {
            if (stage.getStatus() == StageStatus.UNASSIGNED
                    || stage.getStatus() == StageStatus.IN_PROGRESS) {
                PrimaryButton assign = smallButton("Assign users", UiTheme.SOFT_ACCENT,
                        UiTheme.ACCENT_DARK);
                assign.addActionListener(e -> {
                    AssignUsersDialog dialog = new AssignUsersDialog(this, context,
                            projectId, stage.getType());
                    dialog.setVisible(true);
                    buildUi();
                });
                actions.add(assign);
            }
            if (stage.getStatus() == StageStatus.AWAITING_ADMIN) {
                PrimaryButton rework = smallButton("Request rework", UiTheme.SOFT_DANGER,
                        UiTheme.DANGER);
                rework.addActionListener(e -> requestRework(stage.getType()));
                PrimaryButton approve = smallButton("Approve", UiTheme.SUCCESS, Color.WHITE);
                approve.addActionListener(e -> approve(stage.getType()));
                actions.add(rework);
                actions.add(approve);
            }
        } else if (stage.getStatus() == StageStatus.IN_PROGRESS) {
            PrimaryButton finish = smallButton("Complete final check", UiTheme.SUCCESS, Color.WHITE);
            finish.addActionListener(e -> approve(stage.getType()));
            actions.add(finish);
        }

        top.add(left, BorderLayout.WEST);
        top.add(actions, BorderLayout.EAST);
        card.add(top);
        card.add(Box.createVerticalStrut(11));

        if (stage.getType().isFinal()) {
            WrappingTextArea adminOnly = UiTheme.wrapLabel(
                    "This stage is completed by the administrator. No assignees are required.",
                    11, Font.PLAIN, UiTheme.MUTED);
            card.add(adminOnly);
        } else {
            String assigneeText = stage.getAssigneeUsernames().isEmpty()
                    ? "No assignees yet"
                    : stage.getAssigneeUsernames().stream()
                    .map(admin::resolveUserName)
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("");
            WrappingTextArea assignees = UiTheme.wrapLabel("Assignees: " + assigneeText,
                    11, Font.BOLD);
            card.add(assignees);
            card.add(Box.createVerticalStrut(7));

            JPanel progressRow = new JPanel(new BorderLayout(10, 0));
            progressRow.setOpaque(false);
            progressRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel progressText = UiTheme.mutedLabel("Submissions: " + stage.getDoneCount()
                    + " of " + stage.getAssigneeUsernames().size());
            progressText.setFont(UiTheme.font(10));
            JProgressBar bar = new JProgressBar(0,
                    Math.max(1, stage.getAssigneeUsernames().size()));
            bar.setValue(stage.getDoneCount());
            bar.setBorderPainted(false);
            bar.setBackground(UiTheme.SOFT_NEUTRAL);
            bar.setForeground(stage.areAllUsersDone() ? UiTheme.SUCCESS : UiTheme.ACCENT);
            bar.setPreferredSize(new Dimension(200, 8));
            progressRow.add(progressText, BorderLayout.WEST);
            progressRow.add(bar, BorderLayout.CENTER);
            card.add(progressRow);
            card.add(Box.createVerticalStrut(7));

            if (!stage.getAssigneeUsernames().isEmpty()) {
                JPanel ticks = new JPanel();
                ticks.setOpaque(false);
                ticks.setLayout(new BoxLayout(ticks, BoxLayout.Y_AXIS));
                ticks.setAlignmentX(Component.LEFT_ALIGNMENT);
                for (String username : stage.getAssigneeUsernames()) {
                    boolean done = stage.isUserDone(username);
                    WrappingTextArea tick = UiTheme.wrapLabel((done ? "\u2713  " : "\u25CB  ")
                            + admin.resolveUserName(username), 10, Font.BOLD,
                            done ? UiTheme.SUCCESS : UiTheme.MUTED);
                    ticks.add(tick);
                    ticks.add(Box.createVerticalStrut(2));
                }
                card.add(ticks);
            }
        }

        if (stage.getStatus() == StageStatus.LOCKED) {
            StageState previous = previousStage(project, stage.getType());
            String previousName = previous == null ? "the previous stage"
                    : previous.getType().getDisplayName();
            WrappingTextArea locked = UiTheme.wrapLabel("Unlocks after " + previousName
                    + " is approved.", 10, Font.PLAIN, UiTheme.MUTED);
            card.add(Box.createVerticalStrut(8));
            card.add(locked);
        }
        if (stage.getNote() != null && !stage.getNote().isBlank()) {
            WrappingTextArea note = UiTheme.wrapLabel("Stage note: " + stage.getNote(),
                    10, Font.PLAIN, UiTheme.MUTED);
            card.add(Box.createVerticalStrut(8));
            card.add(note);
        }
        if (stage.getAdminDoneAt() != null) {
            WrappingTextArea approved = UiTheme.wrapLabel("Admin action recorded "
                    + UiTheme.formatDateTime(stage.getAdminDoneAt()), 10, Font.PLAIN,
                    UiTheme.SUCCESS);
            card.add(Box.createVerticalStrut(7));
            card.add(approved);
        }
        return card;
    }

    private JPanel buildActivityRow(Activity activity) {
        RoundedPanel row = new RoundedPanel(UiTheme.SURFACE, 12);
        row.setBorderColor(UiTheme.BORDER);
        row.setLayout(new BorderLayout(11, 0));
        row.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        AvatarLabel avatar = new AvatarLabel(initials(activity.getActorName()),
                UiTheme.avatarColor(activity.getActorUsername()));
        row.add(avatar, BorderLayout.WEST);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        WrappingTextArea message = UiTheme.wrapLabel(activity.getMessage(), 11);
        WrappingTextArea meta = UiTheme.wrapLabel(activity.getType().getDisplayName()
                + (activity.getStage() == null ? "" : "  |  " + activity.getStage().getDisplayName())
                + "  |  " + activity.getActorName()
                + "  |  " + UiTheme.formatDateTime(activity.getTimestamp()),
                9, Font.PLAIN, UiTheme.MUTED);
        text.add(message);
        text.add(Box.createVerticalStrut(3));
        text.add(meta);
        row.add(text, BorderLayout.CENTER);
        return row;
    }

    private RoundedPanel baseCard() {
        RoundedPanel card = new RoundedPanel(UiTheme.SURFACE, 14);
        card.setBorderColor(UiTheme.BORDER);
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        return card;
    }

    private JPanel cardHeader(String title, String subtitle) {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(UiTheme.font(14, Font.BOLD));
        titleLabel.setForeground(UiTheme.TEXT);
        JLabel subtitleLabel = UiTheme.mutedLabel(subtitle);
        subtitleLabel.setFont(UiTheme.font(10));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(titleLabel);
        header.add(Box.createVerticalStrut(2));
        header.add(subtitleLabel);
        return header;
    }

    private JPanel detailBlock(String label, String value) {
        JPanel block = new JPanel();
        block.setOpaque(false);
        block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));
        JLabel key = new JLabel(label.toUpperCase());
        key.setFont(UiTheme.font(9, Font.BOLD));
        key.setForeground(UiTheme.MUTED);
        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(UiTheme.font(12, Font.BOLD));
        valueLabel.setForeground(UiTheme.TEXT);
        key.setAlignmentX(Component.LEFT_ALIGNMENT);
        valueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        block.add(key);
        block.add(Box.createVerticalStrut(3));
        block.add(valueLabel);
        return block;
    }

    private JPanel linkRow(String label, String url) {
        JPanel row = new JPanel(new BorderLayout(14, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel key = new JLabel(label);
        key.setFont(UiTheme.font(10, Font.BOLD));
        key.setForeground(UiTheme.MUTED);
        key.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        key.setPreferredSize(new Dimension(120, 18));

        boolean hasUrl = url != null && !url.isBlank();
        WrappingTextArea link = UiTheme.wrapLabel(hasUrl ? url : "Not set", 11, Font.PLAIN,
                hasUrl ? UiTheme.ACCENT_DARK : UiTheme.MUTED);
        if (hasUrl) {
            link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            link.setToolTipText(url);
            link.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    openLink(url);
                }
            });
        }
        JPanel linkHolder = new JPanel(new BorderLayout());
        linkHolder.setOpaque(false);
        linkHolder.add(link, BorderLayout.CENTER);
        row.add(key, BorderLayout.WEST);
        row.add(linkHolder, BorderLayout.CENTER);
        return row;
    }

    private JPanel noteBlock(String label, String text) {
        JPanel block = new JPanel();
        block.setOpaque(false);
        block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));
        block.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel key = new JLabel(label.toUpperCase());
        key.setFont(UiTheme.font(9, Font.BOLD));
        key.setForeground(UiTheme.MUTED);
        key.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextArea area = new JTextArea(text == null || text.isBlank() ? "No notes recorded." : text);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(UiTheme.font(11));
        area.setForeground(UiTheme.TEXT);
        area.setBackground(new Color(0xFAFBFE));
        area.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        area.setAlignmentX(Component.LEFT_ALIGNMENT);
        area.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));

        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER, 1, true));
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));
        scroll.setPreferredSize(new Dimension(500, 66));

        block.add(key);
        block.add(Box.createVerticalStrut(5));
        block.add(scroll);
        return block;
    }

    private PrimaryButton smallButton(String text, Color fill, Color foreground) {
        PrimaryButton button = new PrimaryButton(text, fill, foreground);
        button.setFont(UiTheme.font(10, Font.BOLD));
        button.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        return button;
    }

    private void approve(StageType type) {
        String message = type.isFinal()
                ? "Complete the final admin check and mark this project as complete?"
                : "Approve " + type.getDisplayName() + " and unlock the next stage?";
        int choice = JOptionPane.showConfirmDialog(this, message, "Approve stage",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            admin.approveStage(projectId, type);
            buildUi();
        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private void requestRework(StageType type) {
        String note = JOptionPane.showInputDialog(this,
                "Explain what must be reworked. All submissions will be cleared:",
                "Request rework for " + type.getDisplayName(), JOptionPane.WARNING_MESSAGE);
        if (note == null) {
            return;
        }
        try {
            admin.requestRework(projectId, type, note);
            buildUi();
        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private void deleteProject() {
        Project project = context.getProjectService().requireProject(projectId);
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete '" + project.getTitle() + "'? This cannot be undone.",
                "Delete project", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            admin.deleteProject(projectId);
            dispose();
        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private void openLink(String url) {
        try {
            if (!Desktop.isDesktopSupported()) {
                throw new IllegalStateException("Opening links is not supported on this system.");
            }
            Desktop.getDesktop().browse(new URI(url));
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Could not open link:\n" + url,
                    "Open link", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Workflow action",
                JOptionPane.ERROR_MESSAGE);
    }

    private StageState previousStage(Project project, StageType type) {
        int index = type.ordinal() - 1;
        if (index < 0) {
            return null;
        }
        return project.getStage(StageType.values()[index]);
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
