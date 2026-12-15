package com.mangaflow.view.components;

import com.mangaflow.view.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Rounded, colour-themed button that derives hover and pressed shades from
 * its fill colour and greys itself out when disabled.
 */
public class PrimaryButton extends JButton {
    private Color fillColor;
    private Color textColor;
    private Color hoverColor;
    private final int arc;

    public PrimaryButton(String text, Color fillColor, Color textColor) {
        this(text, fillColor, textColor, 12);
    }

    public PrimaryButton(String text, Color fillColor, Color textColor, int arc) {
        super(text);
        this.fillColor = fillColor;
        this.textColor = textColor;
        this.arc = arc;
        this.hoverColor = adjust(fillColor, -0.06);
        setFont(UiTheme.font(13, Font.BOLD));
        setForeground(textColor);
        setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        setMargin(new java.awt.Insets(0, 0, 0, 0));
        setContentAreaFilled(false);
        setFocusPainted(false);
        setOpaque(false);
        setBorderPainted(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (isEnabled()) {
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                repaint();
            }
        });
    }

    public void setColors(Color fillColor, Color textColor) {
        this.fillColor = fillColor;
        this.textColor = textColor;
        this.hoverColor = adjust(fillColor, -0.06);
        setForeground(textColor);
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension preferred = super.getPreferredSize();
        int textHeight = getFontMetrics(getFont()).getHeight();
        int minimumHeight = textHeight + getInsets().top + getInsets().bottom + 2;
        return new Dimension(preferred.width, Math.max(preferred.height, minimumHeight));
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    private static Color adjust(Color color, double factor) {
        int red = (int) Math.max(0, Math.min(255, color.getRed() + color.getRed() * factor));
        int green = (int) Math.max(0, Math.min(255, color.getGreen() + color.getGreen() * factor));
        int blue = (int) Math.max(0, Math.min(255, color.getBlue() + color.getBlue() * factor));
        return new Color(red, green, blue);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color paintColor;
        if (!isEnabled()) {
            paintColor = UiTheme.SOFT_NEUTRAL;
        } else if (getModel().isPressed()) {
            paintColor = adjust(fillColor, -0.14);
        } else if (getModel().isRollover()) {
            paintColor = hoverColor;
        } else {
            paintColor = fillColor;
        }
        g2.setColor(paintColor);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
        g2.dispose();
        Color desired = isEnabled() ? textColor : UiTheme.MUTED;
        if (!desired.equals(getForeground())) {
            setForeground(desired);
        }
        super.paintComponent(graphics);
    }
}
