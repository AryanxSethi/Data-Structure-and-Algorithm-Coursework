package com.mangaflow.view.components;

import com.mangaflow.view.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;

/**
 * Table cell renderer that draws a numeric percentage as a coloured progress
 * bar.
 */
public class ProgressCellRenderer extends JPanel implements TableCellRenderer {
    private final JProgressBar bar = new JProgressBar(0, 100);

    public ProgressCellRenderer() {
        super(new GridBagLayout());
        setOpaque(true);
        setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
        bar.setBorderPainted(false);
        bar.setStringPainted(false);
        bar.setBackground(UiTheme.SOFT_ACCENT);
        bar.setForeground(UiTheme.ACCENT);
        bar.setPreferredSize(new Dimension(100, 8));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 1;
        constraints.weighty = 0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.CENTER;
        add(bar, constraints);
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                   boolean hasFocus, int row, int column) {
        int progress = value instanceof Number ? ((Number) value).intValue() : 0;
        bar.setValue(progress);
        bar.setForeground(progress >= 100 ? UiTheme.SUCCESS : UiTheme.ACCENT);
        setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
        return this;
    }
}
