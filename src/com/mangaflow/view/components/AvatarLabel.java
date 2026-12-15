package com.mangaflow.view.components;

import com.mangaflow.view.UiTheme;

import javax.swing.JLabel;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Circular initials avatar that paints a centred circle behind centred text.
 * The circle always uses the smaller of the component width and height, so
 * stretching by a parent layout cannot turn it into an oval.
 */
public class AvatarLabel extends JLabel {
    private final Color circleColor;
    private final int avatarSize;

    public AvatarLabel(String initials, Color circleColor) {
        this(initials, circleColor, UiTheme.AVATAR_SIZE);
    }

    public AvatarLabel(String initials, Color circleColor, int size) {
        super(initials, SwingConstants.CENTER);
        this.circleColor = circleColor;
        this.avatarSize = Math.max(12, size);
        setFont(UiTheme.font(Math.max(11, avatarSize / 3), Font.BOLD));
        setForeground(Color.WHITE);
        setVerticalAlignment(SwingConstants.CENTER);
        setOpaque(false);
        setPreferredSize(new Dimension(avatarSize, avatarSize));
        setMinimumSize(new Dimension(avatarSize, avatarSize));
        setMaximumSize(new Dimension(avatarSize, avatarSize));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        int diameter = Math.min(getWidth(), getHeight());
        int x = (getWidth() - diameter) / 2;
        int y = (getHeight() - diameter) / 2;
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(circleColor);
        g2.fillOval(x, y, diameter, diameter);
        g2.dispose();
        super.paintComponent(graphics);
    }
}
