package com.mangaflow.view.admin;

import com.mangaflow.controller.AdminController;
import com.mangaflow.controller.AppContext;
import com.mangaflow.model.Project;
import com.mangaflow.model.StageState;
import com.mangaflow.model.StageType;
import com.mangaflow.model.User;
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
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Modal dialog for selecting role-compatible users to assign to a workflow
 * stage, warning when active submissions would be cleared.
 */
public class AssignUsersDialog extends JDialog {
    private final AppContext context;
    private final AdminController admin;
    private final String projectId;
    private final StageType stageType;
    private final Map<User, JCheckBox> checkboxes = new LinkedHashMap<>();
    private final JLabel selectionLabel = UiTheme.mutedLabel(" ");
    private final WrappingTextArea errorLabel =
            UiTheme.wrapLabel(" ", 11, Font.PLAIN, UiTheme.DANGER);

    public AssignUsersDialog(Window owner, AppContext context, String projectId,
                             StageType stageType) {
        super(owner, "Assign users - " + stageType.getDisplayName(),
                Dialog.ModalityType.APPLICATION_MODAL);
        this.context = context;
        this.admin = context.getAdminController();
        this.projectId = projectId;
        this.stageType = stageType;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(520, 480));
        setSize(580, 620);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(UiTheme.BACKGROUND);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildUserList(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        updateSelectionLabel();
    }

    private JPanel buildHeader() {
        Project project = context.getProjectService().requireProject(projectId);
        StageState stage = project.getStage(stageType);

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(BorderFactory.createEmptyBorder(22, 26, 10, 26));

        JLabel title = UiTheme.titleLabel(stageType.getDisplayName(), 24);
        WrappingTextArea projectLabel = UiTheme.wrapLabel(project.getTitle(), 12,
                Font.PLAIN, UiTheme.MUTED);

        JPanel meta = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        meta.setOpaque(false);
        BadgeLabel roleBadge = new BadgeLabel(
                stageType.getRequiredRole().getDisplayName() + " role required",
                UiTheme.SOFT_ACCENT, UiTheme.ACCENT_DARK);
        meta.add(roleBadge);

        WrappingTextArea description = UiTheme.wrapLabel(stageType.getDescription()
                + " Every assigned user must submit before this stage can move to admin approval.",
                11, Font.PLAIN, UiTheme.MUTED);

        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        meta.setAlignmentX(Component.LEFT_ALIGNMENT);

        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(projectLabel);
        header.add(Box.createVerticalStrut(10));
        header.add(meta);
        header.add(Box.createVerticalStrut(10));
        header.add(description);
        if (stage.getStatus().isActive()) {
            WrappingTextArea warning = UiTheme.wrapLabel("This stage is already active. "
                    + "Removing a submitter will also remove their completed tick.",
                    10, Font.PLAIN, UiTheme.WARNING);
            header.add(Box.createVerticalStrut(8));
            header.add(warning);
        }
        return header;
    }

    private JScrollPane buildUserList() {
        Project project = context.getProjectService().requireProject(projectId);
        StageState stage = project.getStage(stageType);
        List<User> users = admin.getUsersByRole(stageType.getRequiredRole());
        ScrollableColumnPanel list = new ScrollableColumnPanel();
        list.setBorder(BorderFactory.createEmptyBorder(4, 26, 10, 26));

        if (users.isEmpty()) {
            list.add(UiTheme.emptyState("No matching users",
                    "Create a " + stageType.getRequiredRole().getDisplayName()
                            + " account before assigning this stage."));
        } else {
            for (User user : users) {
                RoundedPanel row = new RoundedPanel(UiTheme.SURFACE, 12);
                row.setBorderColor(UiTheme.BORDER);
                row.setLayout(new BorderLayout(10, 0));
                row.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

                AvatarLabel avatar = new AvatarLabel(user.getInitials(),
                        UiTheme.avatarColor(user.getUsername()));
                row.add(avatar, BorderLayout.WEST);

                JPanel text = new JPanel();
                text.setOpaque(false);
                text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
                WrappingTextArea name = UiTheme.wrapLabel(user.getFullName(), 12, Font.BOLD);
                WrappingTextArea username = UiTheme.wrapLabel("@" + user.getUsername(), 10,
                        Font.PLAIN, UiTheme.MUTED);
                text.add(name);
                text.add(Box.createVerticalStrut(2));
                text.add(username);
                row.add(text, BorderLayout.CENTER);

                JCheckBox checkBox = new JCheckBox("Assign");
                checkBox.setOpaque(false);
                checkBox.setFont(UiTheme.font(11, Font.BOLD));
                checkBox.setForeground(UiTheme.TEXT);
                checkBox.setFocusPainted(false);
                checkBox.setSelected(stage.getAssigneeUsernames()
                        .contains(user.getUsername()));
                checkBox.addActionListener(e -> updateSelectionLabel());
                checkboxes.put(user, checkBox);
                row.add(checkBox, BorderLayout.EAST);
                list.add(row);
                list.add(Box.createVerticalStrut(8));
            }
        }

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setBackground(UiTheme.SURFACE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(12, 24, 14, 24)));

        errorLabel.setFont(UiTheme.font(11));
        errorLabel.setForeground(UiTheme.DANGER);
        errorLabel.setVisible(false);
        JPanel messageArea = new JPanel(new BorderLayout());
        messageArea.setOpaque(false);
        messageArea.add(errorLabel, BorderLayout.CENTER);

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
        PrimaryButton clear = new PrimaryButton("Clear", UiTheme.SOFT_NEUTRAL, UiTheme.TEXT);
        clear.addActionListener(e -> {
            checkboxes.values().forEach(box -> box.setSelected(false));
            updateSelectionLabel();
        });
        PrimaryButton cancel = new PrimaryButton("Cancel", UiTheme.SOFT_NEUTRAL, UiTheme.TEXT);
        cancel.addActionListener(e -> dispose());
        PrimaryButton save = UiTheme.primaryButton("Save assignments");
        save.addActionListener(e -> save());
        buttons.add(selectionLabel);
        buttons.add(Box.createHorizontalStrut(12));
        buttons.add(clear);
        buttons.add(Box.createHorizontalStrut(8));
        buttons.add(cancel);
        buttons.add(Box.createHorizontalStrut(8));
        buttons.add(save);

        footer.add(messageArea, BorderLayout.CENTER);
        footer.add(buttons, BorderLayout.EAST);
        getRootPane().setDefaultButton(save);
        return footer;
    }

    private void updateSelectionLabel() {
        long selected = checkboxes.values().stream().filter(JCheckBox::isSelected).count();
        selectionLabel.setText(selected + " selected");
    }

    private void save() {
        errorLabel.setVisible(false);
        List<String> usernames = new ArrayList<>();
        checkboxes.forEach((user, box) -> {
            if (box.isSelected()) {
                usernames.add(user.getUsername());
            }
        });
        try {
            admin.assignUsers(projectId, stageType, usernames);
            dispose();
        } catch (RuntimeException e) {
            errorLabel.setText(e.getMessage() == null ? "Could not save assignments."
                    : e.getMessage());
            errorLabel.setVisible(true);
        }
    }

    private static String escape(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
