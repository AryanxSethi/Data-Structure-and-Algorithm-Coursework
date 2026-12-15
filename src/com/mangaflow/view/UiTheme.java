package com.mangaflow.view;

import com.mangaflow.model.Project;
import com.mangaflow.view.components.PrimaryButton;
import com.mangaflow.view.components.WrappingTextArea;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.event.TableColumnModelEvent;
import javax.swing.event.TableColumnModelListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * Central Swing styling helper supplying colours, fonts, styled component
 * factories, status palettes and shared date formatting.
 */
public final class UiTheme {
    public static final Color BACKGROUND = new Color(0xF5F6FA);
    public static final Color SURFACE = Color.WHITE;
    public static final Color SIDEBAR = new Color(0x141A28);
    public static final Color SIDEBAR_HOVER = new Color(0x222B3E);
    public static final Color SIDEBAR_TEXT = new Color(0xC9D1E3);
    public static final Color ACCENT = new Color(0x2F6FED);
    public static final Color ACCENT_DARK = new Color(0x2358C7);
    public static final Color TEXT = new Color(0x1A2233);
    public static final Color MUTED = new Color(0x6F7787);
    public static final Color BORDER = new Color(0xE1E5EE);
    public static final Color SUCCESS = new Color(0x188A58);
    public static final Color WARNING = new Color(0xB26A00);
    public static final Color DANGER = new Color(0xC23B3B);
    public static final Color SOFT_ACCENT = new Color(0xEAF1FE);
    public static final Color SOFT_SUCCESS = new Color(0xE5F5ED);
    public static final Color SOFT_WARNING = new Color(0xFFF3DD);
    public static final Color SOFT_DANGER = new Color(0xFCEBEA);
    public static final Color SOFT_NEUTRAL = new Color(0xEEF0F5);
    public static final int AVATAR_SIZE = 32;

    private static final String FONT_FAMILY = "Segoe UI";
    private static final int TABLE_ROW_HEIGHT = 42;
    private static final String ROW_HEIGHT_GUARD = "mangaflow.fitRowHeights";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
    private static final Color[] AVATAR_COLORS = {
            new Color(0x2F6FED), new Color(0x0F9D76), new Color(0x9B51E0),
            new Color(0xD97706), new Color(0xC2410C), new Color(0x0E7490)
    };

    private UiTheme() {
    }

    public static void alignLeftChildren(java.awt.Container container) {
        for (Component child : container.getComponents()) {
            if (child instanceof JComponent component) {
                component.setAlignmentX(Component.LEFT_ALIGNMENT);
            }
        }
    }

    public static void install() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        UIManager.put("Label.font", font(13));
        UIManager.put("Button.font", font(13, Font.BOLD));
        UIManager.put("TextField.font", font(13));
        UIManager.put("PasswordField.font", font(13));
        UIManager.put("TextArea.font", font(13));
        UIManager.put("ComboBox.font", font(13));
        UIManager.put("Table.font", font(13));
        UIManager.put("TableHeader.font", font(12, Font.BOLD));
        UIManager.put("TabbedPane.font", font(13, Font.BOLD));
        UIManager.put("ToolTip.font", font(12));
        UIManager.put("OptionPane.messageFont", font(13));
        UIManager.put("OptionPane.buttonFont", font(13, Font.BOLD));
    }

    public static Font font(int size) {
        return new Font(FONT_FAMILY, Font.PLAIN, size);
    }

    public static Font font(int size, int style) {
        return new Font(FONT_FAMILY, style, size);
    }

    public static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(font(13));
        label.setForeground(TEXT);
        return label;
    }

    public static JLabel mutedLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(font(12));
        label.setForeground(MUTED);
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
        return label;
    }

    public static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(font(12, Font.BOLD));
        label.setForeground(TEXT);
        return label;
    }

    public static WrappingTextArea wrapLabel(String text, int size) {
        return wrapLabel(text, size, Font.PLAIN, TEXT);
    }

    public static WrappingTextArea wrapLabel(String text, int size, int style) {
        return wrapLabel(text, size, style, TEXT);
    }

    public static WrappingTextArea wrapLabel(String text, int size, int style, Color color) {
        return new WrappingTextArea(text, font(size, style), color);
    }

    public static JLabel titleLabel(String text, int size) {
        JLabel label = new JLabel(text);
        label.setFont(font(size, Font.BOLD));
        label.setForeground(TEXT);
        return label;
    }

    public static JTextField textField() {
        JTextField field = new JTextField();
        styleTextField(field);
        return field;
    }

    public static JPasswordField passwordField() {
        JPasswordField field = new JPasswordField();
        styleTextField(field);
        return field;
    }

    private static void styleTextField(JTextField field) {
        field.setFont(font(13));
        field.setForeground(TEXT);
        field.setCaretColor(ACCENT);
        field.setBackground(SURFACE);
        field.setSelectionColor(SOFT_ACCENT);
        field.setSelectedTextColor(TEXT);
        field.setBorder(fieldBorder());
        field.setPreferredSize(new Dimension(200, 36));
    }

    public static Border fieldBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(7, 10, 7, 10));
    }

    public static JTextArea textArea(int rows) {
        JTextArea area = new JTextArea(rows, 20);
        area.setFont(font(13));
        area.setForeground(TEXT);
        area.setCaretColor(ACCENT);
        area.setBackground(SURFACE);
        area.setSelectionColor(SOFT_ACCENT);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        return area;
    }

    public static <T> JComboBox<T> comboBox(T[] values) {
        JComboBox<T> combo = new JComboBox<>(values);
        combo.setFont(font(13));
        combo.setForeground(TEXT);
        combo.setBackground(SURFACE);
        combo.setBorder(BorderFactory.createLineBorder(BORDER, 1, true));
        combo.setPreferredSize(new Dimension(200, 36));
        return combo;
    }

    public static JScrollPane scroll(Component view) {
        JScrollPane pane = new JScrollPane(view);
        pane.setBorder(BorderFactory.createLineBorder(BORDER, 1, true));
        pane.getViewport().setBackground(SURFACE);
        pane.getVerticalScrollBar().setUnitIncrement(16);
        return pane;
    }

    public static JScrollPane tableScroll(JTable table) {
        JScrollPane pane = new JScrollPane(table);
        pane.setBorder(BorderFactory.createLineBorder(BORDER, 1, true));
        pane.getViewport().setBackground(SURFACE);
        pane.getVerticalScrollBar().setUnitIncrement(16);
        return pane;
    }

    public static JTable table() {
        JTable table = new JTable();
        styleTable(table);
        return table;
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(TABLE_ROW_HEIGHT);
        table.setFont(font(13));
        table.setForeground(TEXT);
        table.setBackground(SURFACE);
        table.setGridColor(BORDER);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(SOFT_ACCENT);
        table.setSelectionForeground(TEXT);
        table.setFillsViewportHeight(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setFont(font(12, Font.BOLD));
        header.setForeground(MUTED);
        header.setBackground(BACKGROUND);
        header.setPreferredSize(new Dimension(10, 38));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
        header.setDefaultRenderer(new HeaderRenderer(SwingConstants.LEFT));

        table.setDefaultRenderer(Object.class, new WrappingCellRenderer());
        table.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                SwingUtilities.invokeLater(() -> fitRowHeights(table));
            }
        });
        table.getModel().addTableModelListener(event ->
                SwingUtilities.invokeLater(() -> fitRowHeights(table)));
        table.getColumnModel().addColumnModelListener(new TableColumnModelListener() {
            @Override
            public void columnAdded(TableColumnModelEvent event) {
            }

            @Override
            public void columnRemoved(TableColumnModelEvent event) {
            }

            @Override
            public void columnMoved(TableColumnModelEvent event) {
            }

            @Override
            public void columnMarginChanged(javax.swing.event.ChangeEvent event) {
                SwingUtilities.invokeLater(() -> fitRowHeights(table));
            }

            @Override
            public void columnSelectionChanged(javax.swing.event.ListSelectionEvent event) {
            }
        });
    }

    public static void rightAlignColumn(JTable table, int columnIndex) {
        if (table == null || columnIndex < 0 || columnIndex >= table.getColumnCount()) {
            return;
        }
        TableColumn column = table.getColumnModel().getColumn(columnIndex);
        column.setHeaderRenderer(new HeaderRenderer(SwingConstants.RIGHT));
        column.setCellRenderer(new AlignedCellRenderer(SwingConstants.RIGHT));
        SwingUtilities.invokeLater(() -> fitRowHeights(table));
    }

    public static void fitRowHeights(JTable table) {
        if (table == null || Boolean.TRUE.equals(table.getClientProperty(ROW_HEIGHT_GUARD))) {
            return;
        }
        table.putClientProperty(ROW_HEIGHT_GUARD, Boolean.TRUE);
        try {
            for (int row = 0; row < table.getRowCount(); row++) {
                int height = TABLE_ROW_HEIGHT;
                for (int column = 0; column < table.getColumnCount(); column++) {
                    TableCellRenderer renderer = table.getCellRenderer(row, column);
                    Component component = renderer.getTableCellRendererComponent(
                            table, table.getValueAt(row, column), false, false, row, column);
                    if (component instanceof JTextArea area) {
                        int width = table.getColumnModel().getColumn(column).getWidth();
                        if (width > 0) {
                            area.setSize(width, Short.MAX_VALUE);
                            height = Math.max(height, area.getPreferredSize().height);
                        }
                    }
                }
                if (table.getRowHeight(row) != height) {
                    table.setRowHeight(row, height);
                }
            }
        } finally {
            table.putClientProperty(ROW_HEIGHT_GUARD, Boolean.FALSE);
        }
    }

    public static PrimaryButton primaryButton(String text) {
        return new PrimaryButton(text, ACCENT, Color.WHITE);
    }

    public static PrimaryButton softButton(String text) {
        return new PrimaryButton(text, SOFT_ACCENT, ACCENT_DARK);
    }

    public static PrimaryButton dangerButton(String text) {
        return new PrimaryButton(text, SOFT_DANGER, DANGER);
    }

    public static PrimaryButton successButton(String text) {
        return new PrimaryButton(text, SUCCESS, Color.WHITE);
    }

    public static Color[] statusColors(String text) {
        String value = text == null ? "" : text.toLowerCase(Locale.ROOT);
        if (value.contains("overdue") || value.contains("rework") || value.contains("cancelled")) {
            return new Color[]{SOFT_DANGER, DANGER};
        }
        if (value.contains("awaiting") || value.contains("due soon") || value.contains("today")
                || value.contains("pending")) {
            return new Color[]{SOFT_WARNING, WARNING};
        }
        if (value.contains("completed") || value.contains("done") || value.contains("on track")
                || value.contains("ready") || value.contains("approved")) {
            return new Color[]{SOFT_SUCCESS, SUCCESS};
        }
        if (value.contains("locked") || value.contains("unassigned")) {
            return new Color[]{SOFT_NEUTRAL, MUTED};
        }
        if (value.contains("progress") || value.contains("active") || value.contains("submitted")) {
            return new Color[]{SOFT_ACCENT, ACCENT_DARK};
        }
        return new Color[]{SOFT_NEUTRAL, TEXT};
    }

    public static Color avatarColor(String seed) {
        if (seed == null || seed.isBlank()) {
            return AVATAR_COLORS[0];
        }
        int index = (seed.hashCode() & 0x7fffffff) % AVATAR_COLORS.length;
        return AVATAR_COLORS[index];
    }

    public static String formatDate(LocalDate date) {
        return date == null ? "-" : DATE_FORMAT.format(date);
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "-" : DATE_TIME_FORMAT.format(dateTime);
    }

    public static String deadlineStatus(Project project) {
        if (project.isCompleted()) {
            return "Completed";
        }
        if (project.getDeadline() == null) {
            return "No deadline";
        }
        long days = ChronoUnit.DAYS.between(LocalDate.now(), project.getDeadline());
        if (days < 0) {
            return "Overdue";
        }
        if (days == 0) {
            return "Due today";
        }
        if (days <= 3) {
            return "Due soon";
        }
        return "On track";
    }

    public static JPanel emptyState(String title, String subtitle) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        javax.swing.JPanel content = new javax.swing.JPanel();
        content.setOpaque(false);
        content.setLayout(new javax.swing.BoxLayout(content, javax.swing.BoxLayout.Y_AXIS));
        JLabel titleLabel = titleLabel(title, 15);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel subtitleLabel = mutedLabel(subtitle);
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(titleLabel);
        content.add(javax.swing.Box.createVerticalStrut(6));
        content.add(subtitleLabel);
        panel.add(content);
        return panel;
    }

    public static void setEnabledDeep(JComponent component, boolean enabled) {
        component.setEnabled(enabled);
        for (Component child : component.getComponents()) {
            child.setEnabled(enabled);
            if (child instanceof JComponent) {
                setEnabledDeep((JComponent) child, enabled);
            }
        }
    }

    private static final class HeaderRenderer extends DefaultTableCellRenderer {
        private final int alignment;

        private HeaderRenderer(int alignment) {
            this.alignment = alignment;
            setOpaque(true);
            setHorizontalAlignment(alignment);
            setVerticalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            setText(value == null ? "" : value.toString());
            setFont(table.getTableHeader().getFont());
            setForeground(MUTED);
            setBackground(BACKGROUND);
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            return this;
        }
    }

    private static final class AlignedCellRenderer extends DefaultTableCellRenderer {
        private final int alignment;

        private AlignedCellRenderer(int alignment) {
            this.alignment = alignment;
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(alignment);
            setVerticalAlignment(SwingConstants.CENTER);
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            if (!isSelected) {
                setBackground(table.getBackground());
                setForeground(table.getForeground());
            }
            return this;
        }
    }

    private static final class WrappingCellRenderer extends JTextArea implements TableCellRenderer {
        private WrappingCellRenderer() {
            setLineWrap(true);
            setWrapStyleWord(true);
            setOpaque(true);
            setMargin(new Insets(0, 0, 0, 0));
            setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
            setFont(font(13));
            setForeground(TEXT);
            setBackground(SURFACE);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            String text = value == null ? "" : value.toString();
            setText(text);
            setToolTipText(text.isEmpty() ? null : text);
            setFont(table.getFont());
            if (isSelected) {
                setBackground(table.getSelectionBackground());
                setForeground(table.getSelectionForeground());
            } else {
                setBackground(table.getBackground());
                setForeground(table.getForeground());
            }
            return this;
        }
    }
}
