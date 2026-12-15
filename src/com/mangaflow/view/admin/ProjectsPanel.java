package com.mangaflow.view.admin;

import com.mangaflow.controller.AdminController;
import com.mangaflow.controller.AppContext;
import com.mangaflow.model.Project;
import com.mangaflow.service.SortService;
import com.mangaflow.service.ValidationException;
import com.mangaflow.view.MainFrame;
import com.mangaflow.view.UiTheme;
import com.mangaflow.view.components.PrimaryButton;
import com.mangaflow.view.components.ProgressCellRenderer;
import com.mangaflow.view.components.RoundedPanel;
import com.mangaflow.view.components.StatusBadgeRenderer;
import com.mangaflow.view.components.WrappingTextArea;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Administrator screen for searching and sorting projects, opening their
 * detail dialog and creating new projects.
 */
public class ProjectsPanel extends JPanel {
    private final AppContext context;
    private final AdminController admin;
    private final JTextField searchField = UiTheme.textField();
    private final JTextField deadlineField = UiTheme.textField();
    private final JComboBox<AdminController.ProjectSearchMode> modeCombo =
            UiTheme.comboBox(AdminController.ProjectSearchMode.values());
    private final JComboBox<SortService.ProjectSortField> sortCombo =
            UiTheme.comboBox(SortService.ProjectSortField.values());
    private final JCheckBox ascendingBox = new JCheckBox("Ascending", true);
    private final WrappingTextArea noteLabel =
            UiTheme.wrapLabel(" ", 10, Font.PLAIN, UiTheme.MUTED);
    private final JLabel countLabel = UiTheme.mutedLabel(" ");
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final PrimaryButton openButton = UiTheme.softButton("Open project");
    private List<Project> visibleProjects = new ArrayList<>();

    public ProjectsPanel(AppContext context, MainFrame mainFrame) {
        super(new BorderLayout());
        this.context = context;
        this.admin = context.getAdminController();
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(22, 28, 24, 28));

        String[] columns = {"Project", "Pages", "Current stage", "Stage status",
                "Deadline", "Due", "Progress"};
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
        table.getColumnModel().getColumn(5).setCellRenderer(new StatusBadgeRenderer());
        table.getColumnModel().getColumn(6).setCellRenderer(new ProgressCellRenderer());
        int[] widths = {250, 55, 135, 125, 105, 95, 140};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        UiTheme.rightAlignColumn(table, 1);

        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.add(buildHeader());
        north.add(Box.createVerticalStrut(14));
        north.add(buildControls());
        north.add(Box.createVerticalStrut(14));
        UiTheme.alignLeftChildren(north);
        add(north, BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e ->
                openButton.setEnabled(table.getSelectedRow() >= 0));
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    openSelectedProject();
                }
            }
        });

        searchField.addActionListener(e -> applyQuery());
        modeCombo.addActionListener(e -> updateModeState());
        sortCombo.addActionListener(e -> applyQuery());
        ascendingBox.addActionListener(e -> applyQuery());
        updateModeState();
        applyQuery();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = UiTheme.titleLabel("Projects", 28);
        JLabel subtitle = UiTheme.mutedLabel(
                "Search with linear or binary search, sort with merge sort, and manage each workflow.");
        subtitle.setFont(UiTheme.font(12));
        text.add(title);
        text.add(Box.createVerticalStrut(5));
        text.add(subtitle);

        PrimaryButton newProject = UiTheme.primaryButton("New project");
        newProject.addActionListener(e -> {
            ProjectFormDialog dialog = new ProjectFormDialog(
                    SwingUtilities.getWindowAncestor(this), context, null);
            dialog.setVisible(true);
            applyQuery();
        });
        header.add(text, BorderLayout.WEST);
        header.add(newProject, BorderLayout.EAST);
        return header;
    }

    private JPanel buildControls() {
        RoundedPanel controls = new RoundedPanel(UiTheme.SURFACE, 16);
        controls.setBorderColor(UiTheme.BORDER);
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        controls.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        controls.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel firstRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 4));
        firstRow.setOpaque(false);
        JLabel searchLabel = UiTheme.fieldLabel("Search");
        searchField.setPreferredSize(new Dimension(260, 36));
        searchField.setToolTipText("Enter a search value. Use All fields for a partial match.");
        modeCombo.setPreferredSize(new Dimension(200, 36));
        deadlineField.setPreferredSize(new Dimension(130, 36));
        deadlineField.setToolTipText("Used only for the Deadline exact search, format yyyy-MM-dd");
        JLabel deadlineLabel = UiTheme.fieldLabel("Deadline");
        PrimaryButton searchButton = UiTheme.primaryButton("Search");
        searchButton.addActionListener(e -> applyQuery());
        firstRow.add(searchLabel);
        firstRow.add(searchField);
        firstRow.add(modeCombo);
        firstRow.add(deadlineLabel);
        firstRow.add(deadlineField);
        firstRow.add(searchButton);

        JPanel secondRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 4));
        secondRow.setOpaque(false);
        JLabel sortLabel = UiTheme.fieldLabel("Sort by");
        sortCombo.setPreferredSize(new Dimension(150, 36));
        ascendingBox.setOpaque(false);
        ascendingBox.setFont(UiTheme.font(12));
        ascendingBox.setForeground(UiTheme.TEXT);
        ascendingBox.setFocusPainted(false);
        PrimaryButton resetButton = new PrimaryButton("Reset filters",
                UiTheme.SOFT_NEUTRAL, UiTheme.MUTED);
        resetButton.addActionListener(e -> resetFilters());
        secondRow.add(sortLabel);
        secondRow.add(sortCombo);
        secondRow.add(ascendingBox);
        secondRow.add(resetButton);

        noteLabel.setFont(UiTheme.font(10));
        noteLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        controls.add(firstRow);
        controls.add(secondRow);
        controls.add(noteLabel);
        UiTheme.alignLeftChildren(controls);
        return controls;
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
        openButton.setEnabled(false);
        openButton.addActionListener(e -> openSelectedProject());
        footer.add(countLabel, BorderLayout.WEST);
        footer.add(openButton, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private void updateModeState() {
        boolean deadlineMode = modeCombo.getSelectedItem()
                == AdminController.ProjectSearchMode.DEADLINE_EXACT;
        deadlineField.setEnabled(deadlineMode);
        deadlineField.setBackground(deadlineMode ? UiTheme.SURFACE : UiTheme.SOFT_NEUTRAL);
        if (deadlineMode) {
            searchField.setEnabled(false);
            searchField.setBackground(UiTheme.SOFT_NEUTRAL);
        } else {
            searchField.setEnabled(true);
            searchField.setBackground(UiTheme.SURFACE);
        }
    }

    private void resetFilters() {
        searchField.setText("");
        deadlineField.setText("");
        modeCombo.setSelectedItem(AdminController.ProjectSearchMode.ALL);
        sortCombo.setSelectedItem(SortService.ProjectSortField.TITLE);
        ascendingBox.setSelected(true);
        updateModeState();
        applyQuery();
    }

    private void applyQuery() {
        AdminController.ProjectSearchMode mode =
                (AdminController.ProjectSearchMode) modeCombo.getSelectedItem();
        SortService.ProjectSortField sortField =
                (SortService.ProjectSortField) sortCombo.getSelectedItem();
        LocalDate deadline = null;
        if (mode == AdminController.ProjectSearchMode.DEADLINE_EXACT
                && !deadlineField.getText().trim().isEmpty()) {
            try {
                deadline = LocalDate.parse(deadlineField.getText().trim());
            } catch (DateTimeParseException e) {
                showError("Deadline must use the format yyyy-MM-dd.");
                return;
            }
        }
        try {
            AdminController.ProjectListResult result = admin.queryProjects(
                    searchField.getText(), mode, deadline, sortField, ascendingBox.isSelected());
            visibleProjects = new ArrayList<>(result.projects());
            fillTable();
            noteLabel.setForeground(UiTheme.MUTED);
            noteLabel.setText(result.note());
            countLabel.setText(visibleProjects.size() + " project(s) shown");
        } catch (ValidationException e) {
            showError(e.getMessage());
        } catch (RuntimeException e) {
            showError("Could not load projects: " + e.getMessage());
        }
    }

    private void fillTable() {
        tableModel.setRowCount(0);
        for (Project project : visibleProjects) {
            tableModel.addRow(new Object[]{
                    project.getTitle(),
                    project.getPageCount(),
                    project.getCurrentStage().getDisplayName(),
                    project.getCurrentStageState().getStatus().getDisplayName(),
                    UiTheme.formatDate(project.getDeadline()),
                    UiTheme.deadlineStatus(project),
                    project.getProgressPercent()
            });
        }
        openButton.setEnabled(false);
        table.clearSelection();
    }

    private void openSelectedProject() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= visibleProjects.size()) {
            return;
        }
        Project project = visibleProjects.get(row);
        ProjectDetailDialog dialog = new ProjectDetailDialog(
                SwingUtilities.getWindowAncestor(this), context, project.getId());
        dialog.setVisible(true);
        applyQuery();
    }

    private void showError(String message) {
        noteLabel.setForeground(UiTheme.DANGER);
        noteLabel.setText(message);
        JOptionPane.showMessageDialog(this, message, "Project search",
                JOptionPane.WARNING_MESSAGE);
    }
}
