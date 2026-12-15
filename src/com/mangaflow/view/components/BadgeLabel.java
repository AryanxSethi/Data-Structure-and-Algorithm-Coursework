package com.mangaflow.view.components;

import com.mangaflow.view.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Rounded label used for coloured status and role badges.
 */
public class BadgeLabel extends JLabel {
    private Color fillColor;
    private Color textColor;

    public BadgeLabel(String text, Color fillColor, Color textColor) {
        super(text);
        this.fillColor = fillColor;
        this.textColor = textColor;
        setFont(UiTheme.font(11, java.awt.Font.BOLD));
        setForeground(textColor);
        setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        setOpaque(false);
    }

    public void setColors(Color fillColor, Color textColor) {
        this.fillColor = fillColor;
        this.textColor = textColor;
        setForeground(textColor);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(fillColor);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
        g2.dispose();
        super.paintComponent(graphics);
    }
}
