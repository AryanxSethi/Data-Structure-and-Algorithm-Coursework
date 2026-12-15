package com.mangaflow.view.user;

import com.mangaflow.controller.AppContext;
import com.mangaflow.model.StageStatus;
import com.mangaflow.model.User;
import com.mangaflow.service.DashboardService;
import com.mangaflow.view.UiTheme;
import com.mangaflow.view.components.PrimaryButton;
import com.mangaflow.view.components.RoundedPanel;
import com.mangaflow.view.components.StatusBadgeRenderer;
import com.mangaflow.view.components.WrappingTextArea;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * General-user screen listing assigned tasks, filterable by submission state,
 * with access to the task dialog.
 */
public class MyTasksPanel extends JPanel {
    private final AppContext context;
    private final User currentUser;
    private final DashboardService dashboard;
    private final JComboBox<TaskFilter> filterCombo =
            UiTheme.comboBox(TaskFilter.values());
    private final JLabel countLabel = UiTheme.mutedLabel(" ");
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final PrimaryButton openButton = UiTheme.primaryButton("Open task");
    private List<DashboardService.TaskInfo> visibleTasks = new ArrayList<>();

    public MyTasksPanel(AppContext context) {
        super(new BorderLayout());
        this.context = context;
        this.currentUser = context.getCurrentUser();
        this.dashboard = context.getDashboardService();
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(22, 28, 24, 28));

        String[] columns = {"Project", "Stage", "Deadline", "Due", "My status", "Team progress"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        UiTheme.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(3).setCellRenderer(new StatusBadgeRenderer());
        table.getColumnModel().getColumn(4).setCellRenderer(new StatusBadgeRenderer());
        table.getColumnModel().getColumn(0).setPreferredWidth(290);
        table.getColumnModel().getColumn(1).setPreferredWidth(150);
        table.getColumnModel().getColumn(2).setPreferredWidth(110);
        table.getColumnModel().getColumn(3).setPreferredWidth(95);
        table.getColumnModel().getColumn(4).setPreferredWidth(110);
        table.getColumnModel().getColumn(5).setPreferredWidth(110);
        UiTheme.rightAlignColumn(table, 5);

        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.add(buildHeader());
        north.add(Box.createVerticalStrut(14));
        north.add(buildFilterCard());
        north.add(Box.createVerticalStrut(14));
        UiTheme.alignLeftChildren(north);
        add(north, BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e ->
                openButton.setEnabled(table.getSelectedRow() >= 0));
        table.setRowSelectionAllowed(true);
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    openSelected();
                }
            }
        });
        filterCombo.addActionListener(e -> applyFilter());

        refresh();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = UiTheme.titleLabel("My tasks", 28);
        JLabel subtitle = UiTheme.mutedLabel(
                "Everything assigned to you, ordered by project deadline.");
        subtitle.setFont(UiTheme.font(12));
        text.add(title);
        text.add(Box.createVerticalStrut(5));
        text.add(subtitle);

        PrimaryButton refresh = UiTheme.softButton("Refresh");
        refresh.addActionListener(e -> refresh());
        header.add(text, BorderLayout.WEST);
        header.add(refresh, BorderLayout.EAST);
        return header;
    }

    private JPanel buildFilterCard() {
        RoundedPanel card = new RoundedPanel(UiTheme.SURFACE, 14);
        card.setBorderColor(UiTheme.BORDER);
        card.setLayout(new BorderLayout(12, 0));
        card.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        JLabel show = UiTheme.fieldLabel("Show");
        filterCombo.setPreferredSize(new Dimension(190, 34));
        left.add(show);
        left.add(filterCombo);
        left.add(countLabel);

        openButton.setEnabled(false);
        openButton.addActionListener(e -> openSelected());

        card.add(left, BorderLayout.WEST);
        card.add(openButton, BorderLayout.EAST);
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
        WrappingTextArea help = UiTheme.wrapLabel("Open a task to review team progress, "
                + "project links and submit or undo your work.", 10, java.awt.Font.PLAIN, UiTheme.MUTED);
        card.add(help, BorderLayout.SOUTH);
        return card;
    }

    private void refresh() {
        List<DashboardService.TaskInfo> all = dashboard.getTasksForUser(
                currentUser.getUsername());
        TaskFilter filter = (TaskFilter) filterCombo.getSelectedItem();
        visibleTasks = new ArrayList<>();
        for (DashboardService.TaskInfo task : all) {
            if (filter == null || filter.matches(task, currentUser.getUsername())) {
                visibleTasks.add(task);
            }
        }
        fillTable();
    }

    private void applyFilter() {
        List<DashboardService.TaskInfo> all = dashboard.getTasksForUser(
                currentUser.getUsername());
        TaskFilter filter = (TaskFilter) filterCombo.getSelectedItem();
        visibleTasks = new ArrayList<>();
        for (DashboardService.TaskInfo task : all) {
            if (filter == null || filter.matches(task, currentUser.getUsername())) {
                visibleTasks.add(task);
            }
        }
        fillTable();
    }

    private void fillTable() {
        tableModel.setRowCount(0);
        for (DashboardService.TaskInfo task : visibleTasks) {
            tableModel.addRow(new Object[]{
                    task.project().getTitle(),
                    task.stage().getType().getDisplayName(),
                    UiTheme.formatDate(task.project().getDeadline()),
                    UiTheme.deadlineStatus(task.project()),
                    userStatus(task),
                    task.stage().getDoneCount() + " / "
                            + task.stage().getAssigneeUsernames().size()
            });
        }
        countLabel.setText(visibleTasks.size() + " task(s)");
        countLabel.setFont(UiTheme.font(10));
        table.clearSelection();
        openButton.setEnabled(false);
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

    private void openSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= visibleTasks.size()) {
            return;
        }
        DashboardService.TaskInfo task = visibleTasks.get(row);
        UserTaskDialog dialog = new UserTaskDialog(
                SwingUtilities.getWindowAncestor(this), context,
                task.project().getId(), task.stage().getType());
        dialog.setVisible(true);
        refresh();
    }

    private enum TaskFilter {
        ALL("All tasks"),
        TO_SUBMIT("To submit"),
        AWAITING("Awaiting admin"),
        COMPLETED("Completed");

        private final String label;

        TaskFilter(String label) {
            this.label = label;
        }

        boolean matches(DashboardService.TaskInfo task, String username) {
            StageStatus status = task.stage().getStatus();
            return switch (this) {
                case ALL -> true;
                case TO_SUBMIT -> status == StageStatus.IN_PROGRESS
                        && !task.stage().isUserDone(username);
                case AWAITING -> status == StageStatus.AWAITING_ADMIN;
                case COMPLETED -> status == StageStatus.COMPLETED;
            };
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
