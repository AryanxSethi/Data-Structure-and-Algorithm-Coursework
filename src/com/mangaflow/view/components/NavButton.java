package com.mangaflow.view.components;

import com.mangaflow.view.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Sidebar navigation button with active-state and hover painting.
 */
public class NavButton extends JButton {
    private boolean active;
    private boolean hover;

    public NavButton(String text) {
        super(text);
        setFont(UiTheme.font(13, java.awt.Font.BOLD));
        setForeground(UiTheme.SIDEBAR_TEXT);
        setHorizontalAlignment(SwingConstants.LEFT);
        setBorder(BorderFactory.createEmptyBorder(11, 18, 11, 14));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        getModel().addChangeListener(e -> {
            hover = getModel().isRollover();
            repaint();
        });
    }

    public void setActive(boolean active) {
        this.active = active;
        setForeground(active ? Color.WHITE : UiTheme.SIDEBAR_TEXT);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (active) {
            g2.setColor(new Color(0x263250));
            g2.fillRoundRect(8, 2, getWidth() - 16, getHeight() - 4, 10, 10);
            g2.setColor(UiTheme.ACCENT);
            g2.fillRoundRect(0, 8, 3, getHeight() - 16, 3, 3);
        } else if (hover) {
            g2.setColor(UiTheme.SIDEBAR_HOVER);
            g2.fillRoundRect(8, 2, getWidth() - 16, getHeight() - 4, 10, 10);
        }
        g2.dispose();
        super.paintComponent(graphics);
    }
}
