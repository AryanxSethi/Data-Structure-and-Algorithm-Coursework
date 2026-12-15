package com.mangaflow.view.components;

import com.mangaflow.view.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;

/**
 * Table cell renderer that converts status text into a colour-coded badge.
 */
public class StatusBadgeRenderer extends JPanel implements TableCellRenderer {
    private final BadgeLabel badge = new BadgeLabel("", UiTheme.SOFT_NEUTRAL, UiTheme.TEXT);

    public StatusBadgeRenderer() {
        super(new GridBagLayout());
        setOpaque(true);
        setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.anchor = GridBagConstraints.WEST;
        constraints.weightx = 0;
        constraints.weighty = 0;
        add(badge, constraints);
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                   boolean hasFocus, int row, int column) {
        String text = value == null ? "" : value.toString();
        Color[] colors = UiTheme.statusColors(text);
        badge.setText(text);
        badge.setColors(colors[0], colors[1]);
        setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
        return this;
    }
}
