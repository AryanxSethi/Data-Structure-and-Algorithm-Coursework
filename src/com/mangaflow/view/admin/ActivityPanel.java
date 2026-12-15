package com.mangaflow.view.admin;

import com.mangaflow.controller.AppContext;
import com.mangaflow.model.Activity;
import com.mangaflow.view.UiTheme;
import com.mangaflow.view.components.PrimaryButton;
import com.mangaflow.view.components.RoundedPanel;
import com.mangaflow.view.components.StatusBadgeRenderer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;

/**
 * Administrator table view listing the full audit trail with a manual refresh
 * control.
 */
public class ActivityPanel extends JPanel {
    private final AppContext context;
    private final DefaultTableModel tableModel;
    private final JLabel countLabel = UiTheme.mutedLabel(" ");

    public ActivityPanel(AppContext context) {
        super(new BorderLayout());
        this.context = context;
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(22, 28, 24, 28));

        String[] columns = {"Time", "Actor", "Action", "Project", "Stage", "Details"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(tableModel);
        UiTheme.styleTable(table);
        table.getColumnModel().getColumn(2).setCellRenderer(new StatusBadgeRenderer());
        table.getColumnModel().getColumn(0).setPreferredWidth(165);
        table.getColumnModel().getColumn(1).setPreferredWidth(150);
        table.getColumnModel().getColumn(2).setPreferredWidth(160);
        table.getColumnModel().getColumn(3).setPreferredWidth(150);
        table.getColumnModel().getColumn(4).setPreferredWidth(125);
        table.getColumnModel().getColumn(5).setPreferredWidth(250);

        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.add(buildHeader());
        north.add(Box.createVerticalStrut(16));
        UiTheme.alignLeftChildren(north);
        add(north, BorderLayout.NORTH);
        add(buildTableCard(table), BorderLayout.CENTER);

        refresh();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = UiTheme.titleLabel("Activity history", 28);
        JLabel subtitle = UiTheme.mutedLabel(
                "A complete audit trail of workflow, project and account events.");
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

    private JPanel buildTableCard(JTable table) {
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
        footer.add(countLabel, BorderLayout.WEST);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private void refresh() {
        List<Activity> activities = context.getDashboardService()
                .getRecentActivity(Integer.MAX_VALUE);
        tableModel.setRowCount(0);
        for (Activity activity : activities) {
            tableModel.addRow(new Object[]{
                    UiTheme.formatDateTime(activity.getTimestamp()),
                    activity.getActorName(),
                    activity.getType().getDisplayName(),
                    activity.getProjectTitle() == null ? "-" : activity.getProjectTitle(),
                    activity.getStage() == null ? "-" : activity.getStage().getDisplayName(),
                    activity.getMessage()
            });
        }
        countLabel.setText(activities.size() + " event(s) recorded");
    }
}
