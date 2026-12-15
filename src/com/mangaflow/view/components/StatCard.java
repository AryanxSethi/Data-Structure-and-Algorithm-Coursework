package com.mangaflow.view.components;

import com.mangaflow.view.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;

/**
 * Dashboard KPI card showing a title, a large value and a coloured hint with
 * an accent dot.
 */
public class StatCard extends RoundedPanel {
    private final JLabel valueLabel;
    private final WrappingTextArea hintLabel;

    public StatCard(String title, String value, String hint, Color accent) {
        super(UiTheme.SURFACE, 16);
        setBorderColor(UiTheme.BORDER);
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        setPreferredSize(new Dimension(150, 118));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel titleLabel = new JLabel(title.toUpperCase());
        titleLabel.setFont(UiTheme.font(10, java.awt.Font.BOLD));
        titleLabel.setForeground(UiTheme.MUTED);
        JPanel dot = new JPanel();
        dot.setBackground(accent);
        dot.setPreferredSize(new Dimension(8, 8));
        top.add(titleLabel, BorderLayout.WEST);
        top.add(dot, BorderLayout.EAST);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new javax.swing.BoxLayout(center, javax.swing.BoxLayout.Y_AXIS));
        valueLabel = new JLabel(value);
        valueLabel.setFont(UiTheme.font(26, java.awt.Font.BOLD));
        valueLabel.setForeground(UiTheme.TEXT);
        valueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        hintLabel = UiTheme.wrapLabel(hint, 11, java.awt.Font.PLAIN, accent);
        center.add(valueLabel);
        center.add(hintLabel);

        add(top, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
    }

    public void update(String value, String hint) {
        valueLabel.setText(value);
        hintLabel.setText(hint);
    }
}
