package com.mangaflow.view.admin;

import com.mangaflow.controller.AppContext;
import com.mangaflow.model.User;
import com.mangaflow.service.ValidationException;
import com.mangaflow.view.UiTheme;
import com.mangaflow.view.components.PrimaryButton;
import com.mangaflow.view.components.RoundedPanel;
import com.mangaflow.view.components.WrappingTextArea;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Administrator screen listing user accounts with task counts, protected
 * admin handling and edit/delete actions.
 */
public class UsersPanel extends JPanel {
    private final AppContext context;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JLabel countLabel = UiTheme.mutedLabel(" ");
    private final PrimaryButton editButton = UiTheme.softButton("Edit user");
    private final PrimaryButton deleteButton = UiTheme.dangerButton("Delete user");
    private List<User> visibleUsers = new ArrayList<>();

    public UsersPanel(AppContext context) {
        super(new BorderLayout());
        this.context = context;
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(22, 28, 24, 28));

        String[] columns = {"Full name", "Username", "Role", "Active tasks", "Created"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        UiTheme.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(2).setCellRenderer(
                new com.mangaflow.view.components.StatusBadgeRenderer());
        table.getColumnModel().getColumn(0).setPreferredWidth(200);
        table.getColumnModel().getColumn(1).setPreferredWidth(120);
        table.getColumnModel().getColumn(2).setPreferredWidth(120);
        table.getColumnModel().getColumn(3).setPreferredWidth(95);
        table.getColumnModel().getColumn(4).setPreferredWidth(120);
        UiTheme.rightAlignColumn(table, 3);

        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.add(buildHeader());
        north.add(Box.createVerticalStrut(16));
        north.add(buildInfoCard());
        north.add(Box.createVerticalStrut(16));
        UiTheme.alignLeftChildren(north);
        add(north, BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> updateActions());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    editSelected();
                }
            }
        });

        refresh();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = UiTheme.titleLabel("Users", 28);
        JLabel subtitle = UiTheme.mutedLabel(
                "Administrator-created accounts, workflow roles and credential export.");
        subtitle.setFont(UiTheme.font(12));
        text.add(title);
        text.add(Box.createVerticalStrut(5));
        text.add(subtitle);

        PrimaryButton addUser = UiTheme.primaryButton("Add user");
        addUser.addActionListener(e -> {
            UserFormDialog dialog = new UserFormDialog(
                    SwingUtilities.getWindowAncestor(this), context, null);
            dialog.setVisible(true);
            refresh();
        });
        header.add(text, BorderLayout.WEST);
        header.add(addUser, BorderLayout.EAST);
        return header;
    }

    private JPanel buildInfoCard() {
        RoundedPanel card = new RoundedPanel(UiTheme.SOFT_ACCENT, 12);
        card.setLayout(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        WrappingTextArea label = UiTheme.wrapLabel("Credentials file: "
                + context.getLoginDetailsFile().toAbsolutePath(), 11, Font.PLAIN, UiTheme.ACCENT_DARK);
        label.setToolTipText("Plain-text export used only for this coursework demo.");
        card.add(label, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildTableCard() {
        RoundedPanel card = new RoundedPanel(UiTheme.SURFACE, 16);
        card.setBorderColor(UiTheme.BORDER);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JScrollPane scroll = UiTheme.tableScroll(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER, 1, true));
        card.add(scroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        countLabel.setFont(UiTheme.font(10));

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        editButton.addActionListener(e -> editSelected());
        deleteButton.addActionListener(e -> deleteSelected());
        actions.add(editButton);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(deleteButton);

        footer.add(countLabel, BorderLayout.WEST);
        footer.add(actions, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private void refresh() {
        visibleUsers = context.getAdminController().getAllUsers();
        tableModel.setRowCount(0);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM yyyy");
        for (User user : visibleUsers) {
            tableModel.addRow(new Object[]{
                    user.getFullName(),
                    "@" + user.getUsername(),
                    user.getRole().getDisplayName(),
                    user.isAdmin() ? "-" : context.getValidationService()
                            .countActiveAssignments(user.getUsername()),
                    user.getCreatedAt() == null ? "-" : formatter.format(user.getCreatedAt())
            });
        }
        countLabel.setText(visibleUsers.size() + " account(s)  |  Admin accounts are protected");
        table.clearSelection();
        updateActions();
    }

    private void updateActions() {
        int row = table.getSelectedRow();
        boolean selected = row >= 0 && row < visibleUsers.size();
        boolean adminSelected = selected && visibleUsers.get(row).isAdmin();
        editButton.setEnabled(selected && !adminSelected);
        deleteButton.setEnabled(selected && !adminSelected);
    }

    private void editSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= visibleUsers.size()) {
            return;
        }
        User user = visibleUsers.get(row);
        if (user.isAdmin()) {
            JOptionPane.showMessageDialog(this,
                    "The administrator account cannot be edited.",
                    "Protected account", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        UserFormDialog dialog = new UserFormDialog(
                SwingUtilities.getWindowAncestor(this), context, user);
        dialog.setVisible(true);
        refresh();
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= visibleUsers.size()) {
            return;
        }
        User user = visibleUsers.get(row);
        if (user.isAdmin()) {
            JOptionPane.showMessageDialog(this,
                    "The administrator account cannot be deleted.",
                    "Protected account", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete @" + user.getUsername() + " (" + user.getFullName() + ")?\n"
                        + "Their credential entry will also be removed from login-details.txt.",
                "Delete user", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            context.getAdminController().deleteUser(user);
            refresh();
        } catch (ValidationException e) {
            JOptionPane.showMessageDialog(this, e.getFirstError(),
                    "Cannot delete user", JOptionPane.WARNING_MESSAGE);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Delete failed", JOptionPane.ERROR_MESSAGE);
        }
    }
}
