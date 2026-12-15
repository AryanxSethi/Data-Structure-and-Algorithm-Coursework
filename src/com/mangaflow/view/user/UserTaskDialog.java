package com.mangaflow.view.user;

import com.mangaflow.controller.AppContext;
import com.mangaflow.model.Project;
import com.mangaflow.model.StageState;
import com.mangaflow.model.StageStatus;
import com.mangaflow.model.StageType;
import com.mangaflow.model.User;
import com.mangaflow.view.UiTheme;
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

/**
 * Modal task view for a general user, showing stage progress and workspace
 * links with controls to submit or undo their work.
 */
public class UserTaskDialog extends JDialog {
    private final AppContext context;
    private final String projectId;
    private final StageType stageType;
    private final User currentUser;
    private final Project project;
    private final StageState stage;

    public UserTaskDialog(Window owner, AppContext context, String projectId,
                          StageType stageType) {
        super(owner, "My task", Dialog.ModalityType.APPLICATION_MODAL);
        this.context = context;
        this.projectId = projectId;
        this.stageType = stageType;
        this.currentUser = context.getCurrentUser();
        this.project = context.getProjectService().requireProject(projectId);
        this.stage = project.getStage(stageType);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(760, 600));
        setSize(880, 720);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(UiTheme.BACKGROUND);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildContent(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(20, 26, 16, 26)));

        WrappingTextArea title = UiTheme.wrapLabel(project.getTitle(), 24, Font.BOLD);
        JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        badges.setOpaque(false);
        Color[] stageColors = UiTheme.statusColors(stage.getStatus().getDisplayName());
        badges.add(new BadgeLabel(stage.getStatus().getDisplayName(),
                stageColors[0], stageColors[1]));
        Color[] deadlineColors = UiTheme.statusColors(UiTheme.deadlineStatus(project));
        badges.add(new BadgeLabel(UiTheme.deadlineStatus(project),
                deadlineColors[0], deadlineColors[1]));
        badges.add(new BadgeLabel(stageType.getDisplayName(),
                UiTheme.SOFT_ACCENT, UiTheme.ACCENT_DARK));

        WrappingTextArea meta = UiTheme.wrapLabel("Stage " + stageType.getOrder() + " of 5  |  "
                + stageType.getRequiredRole().getDisplayName() + "  |  Deadline "
                + UiTheme.formatDate(project.getDeadline()), 11, Font.PLAIN, UiTheme.MUTED);

        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        badges.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(title);
        header.add(Box.createVerticalStrut(7));
        header.add(badges);
        header.add(Box.createVerticalStrut(7));
        header.add(meta);
        return header;
    }

    private JScrollPane buildContent() {
        ScrollableColumnPanel content = new ScrollableColumnPanel();
        content.setBorder(BorderFactory.createEmptyBorder(16, 26, 20, 26));
        content.add(buildAssignmentCard());
        content.add(Box.createVerticalStrut(13));
        content.add(buildProjectCard());
        content.add(Box.createVerticalStrut(13));
        content.add(buildLinksCard());
        if (stage.getNote() != null && !stage.getNote().isBlank()) {
            content.add(Box.createVerticalStrut(13));
            content.add(buildNoteCard());
        }

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UiTheme.BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        return scroll;
    }

    private JPanel buildAssignmentCard() {
        RoundedPanel card = baseCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(cardHeader("Your assignment", "What you need to submit for this stage"));
        card.add(Box.createVerticalStrut(12));

        JPanel grid = new JPanel(new GridLayout(1, 3, 18, 0));
        grid.setOpaque(false);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        grid.add(detailBlock("Your role", stageType.getRequiredRole().getDisplayName()));
        grid.add(detailBlock("Your submission", yourStatusText()));
        grid.add(detailBlock("Team", stage.getDoneCount() + " of "
                + stage.getAssigneeUsernames().size() + " submitted"));
        card.add(grid);
        card.add(Box.createVerticalStrut(13));

        JProgressBar bar = new JProgressBar(0,
                Math.max(1, stage.getAssigneeUsernames().size()));
        bar.setValue(stage.getDoneCount());
        bar.setBorderPainted(false);
        bar.setBackground(UiTheme.SOFT_NEUTRAL);
        bar.setForeground(stage.areAllUsersDone() ? UiTheme.SUCCESS : UiTheme.ACCENT);
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 9));
        bar.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(bar);
        card.add(Box.createVerticalStrut(11));

        if (stage.getAssigneeUsernames().isEmpty()) {
            card.add(UiTheme.wrapLabel("No assignees have been set for this stage.",
                    11, Font.PLAIN, UiTheme.MUTED));
        } else {
            JPanel ticks = new JPanel();
            ticks.setOpaque(false);
            ticks.setLayout(new BoxLayout(ticks, BoxLayout.Y_AXIS));
            ticks.setAlignmentX(Component.LEFT_ALIGNMENT);
            for (String username : stage.getAssigneeUsernames()) {
                boolean done = stage.isUserDone(username);
                String displayName = context.getUserService().findUser(username)
                        .map(User::getFullName).orElse(username);
                WrappingTextArea tick = UiTheme.wrapLabel((done ? "\u2713  " : "\u25CB  ")
                        + displayName, 10, Font.BOLD, done ? UiTheme.SUCCESS : UiTheme.MUTED);
                ticks.add(tick);
                ticks.add(Box.createVerticalStrut(2));
            }
            card.add(ticks);
        }
        return card;
    }

    private JPanel buildProjectCard() {
        RoundedPanel card = baseCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(cardHeader("Project brief", "Shared context for this chapter"));
        card.add(Box.createVerticalStrut(12));

        JPanel grid = new JPanel(new GridLayout(1, 3, 18, 0));
        grid.setOpaque(false);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        grid.add(detailBlock("Pages", String.valueOf(project.getPageCount())));
        grid.add(detailBlock("Deadline", UiTheme.formatDate(project.getDeadline())));
        grid.add(detailBlock("Time status", UiTheme.deadlineStatus(project)));
        card.add(grid);
        card.add(Box.createVerticalStrut(13));

        JTextArea description = new JTextArea(project.getDescription().isBlank()
                ? "No description provided." : project.getDescription());
        description.setEditable(false);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setFont(UiTheme.font(11));
        description.setForeground(UiTheme.TEXT);
        description.setBackground(new Color(0xFAFBFE));
        description.setBorder(BorderFactory.createEmptyBorder(9, 11, 9, 11));
        JScrollPane scroll = new JScrollPane(description);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER, 1, true));
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        scroll.setPreferredSize(new Dimension(600, 68));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
        card.add(scroll);
        return card;
    }

    private JPanel buildLinksCard() {
        RoundedPanel card = baseCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(cardHeader("Workspace links", "Open the files you need for this stage"));
        card.add(Box.createVerticalStrut(12));
        card.add(linkRow("Shared drive", project.getSharedDriveUrl()));
        card.add(Box.createVerticalStrut(8));
        card.add(linkRow("Raw pages", project.getRawPagesUrl()));
        card.add(Box.createVerticalStrut(8));
        card.add(linkRow("Cleaned pages", project.getCleanedPagesUrl()));
        card.add(Box.createVerticalStrut(8));
        card.add(linkRow("Translated pages", project.getTranslatedPagesUrl()));
        return card;
    }

    private JPanel buildNoteCard() {
        RoundedPanel card = new RoundedPanel(UiTheme.SOFT_WARNING, 14);
        card.setBorderColor(new Color(0xF2DFB5));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel title = new JLabel("Stage note");
        title.setFont(UiTheme.font(12, Font.BOLD));
        title.setForeground(UiTheme.WARNING);
        WrappingTextArea note = UiTheme.wrapLabel(stage.getNote(), 11);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(5));
        card.add(note);
        return card;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setBackground(UiTheme.SURFACE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(11, 24, 13, 24)));

        WrappingTextArea status = UiTheme.wrapLabel(statusMessage(), 10, Font.PLAIN, UiTheme.MUTED);
        JPanel statusArea = new JPanel(new BorderLayout());
        statusArea.setOpaque(false);
        statusArea.add(status, BorderLayout.CENTER);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        PrimaryButton close = new PrimaryButton("Close", UiTheme.SOFT_NEUTRAL, UiTheme.TEXT);
        close.addActionListener(e -> dispose());
        actions.add(close);

        boolean assigned = stage.getAssigneeUsernames().contains(currentUser.getUsername());
        if (assigned && !stageType.isFinal() && stage.getStatus() != StageStatus.COMPLETED) {
            if (stage.isUserDone(currentUser.getUsername())) {
                PrimaryButton undo = UiTheme.dangerButton("Undo submission");
                undo.addActionListener(e -> undo());
                actions.add(Box.createHorizontalStrut(8));
                actions.add(undo);
            } else if (stage.getStatus() == StageStatus.IN_PROGRESS) {
                PrimaryButton done = UiTheme.successButton("Mark as done");
                done.addActionListener(e -> markDone());
                actions.add(Box.createHorizontalStrut(8));
                actions.add(done);
            }
        }

        footer.add(statusArea, BorderLayout.CENTER);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    private RoundedPanel baseCard() {
        RoundedPanel card = new RoundedPanel(UiTheme.SURFACE, 14);
        card.setBorderColor(UiTheme.BORDER);
        card.setBorder(BorderFactory.createEmptyBorder(15, 17, 15, 17));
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

    private String yourStatusText() {
        if (stage.isUserDone(currentUser.getUsername())) {
            return "Submitted";
        }
        if (stage.getStatus() == StageStatus.COMPLETED) {
            return "Completed";
        }
        if (stage.getStatus() == StageStatus.IN_PROGRESS) {
            return "To do";
        }
        return stage.getStatus().getDisplayName();
    }

    private String statusMessage() {
        if (stage.getStatus() == StageStatus.COMPLETED) {
            return "This stage has been approved by the administrator.";
        }
        if (stage.isUserDone(currentUser.getUsername())) {
            return "Your submission was recorded "
                    + UiTheme.formatDateTime(stage.getUserDoneTime(currentUser.getUsername()))
                    + ". You can undo it before admin approval.";
        }
        if (stage.getStatus() == StageStatus.IN_PROGRESS) {
            return "Your work is open. Submit when your part is complete.";
        }
        if (stage.getStatus() == StageStatus.AWAITING_ADMIN) {
            return "Waiting for administrator review.";
        }
        return "This stage is not open yet.";
    }

    private void markDone() {
        int choice = JOptionPane.showConfirmDialog(this,
                "Mark your " + stageType.getDisplayName() + " work as done?\n"
                        + "The stage moves to admin approval after every assignee submits.",
                "Submit work", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            context.getUserTaskController().markDone(projectId, stageType);
            JOptionPane.showMessageDialog(this, "Your submission was saved.",
                    "Task updated", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Could not submit", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void undo() {
        int choice = JOptionPane.showConfirmDialog(this,
                "Withdraw your submission? The stage will return to in progress.",
                "Undo submission", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            context.getUserTaskController().undoDone(projectId, stageType);
            JOptionPane.showMessageDialog(this, "Your submission was withdrawn.",
                    "Submission undone", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Could not undo", JOptionPane.ERROR_MESSAGE);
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

    private static String escape(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
