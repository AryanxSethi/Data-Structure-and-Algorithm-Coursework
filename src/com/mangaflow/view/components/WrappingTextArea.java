package com.mangaflow.view.components;

import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.text.DefaultCaret;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.Rectangle;

/**
 * Read-only text component that wraps at the width of its parent container
 * and reports a matching preferred height. This keeps long labels, messages
 * and URLs visible without clipping when a window is resized.
 */
public class WrappingTextArea extends JTextArea {
    private static final int FALLBACK_WIDTH = 240;

    private boolean computingSize;
    private int laidOutWidth = -1;

    public WrappingTextArea(String text, Font font, Color foreground) {
        super(text == null ? "" : text);
        setFont(font);
        setForeground(foreground);
        setEditable(false);
        setFocusable(false);
        setRequestFocusEnabled(false);
        setOpaque(false);
        setLineWrap(true);
        setWrapStyleWord(true);
        setBorder(null);
        setMargin(new Insets(0, 0, 0, 0));
        setAlignmentX(Component.LEFT_ALIGNMENT);
        setCursor(null);
        setCaret(new NonScrollingCaret());
    }

    private static final class NonScrollingCaret extends DefaultCaret {
        private NonScrollingCaret() {
            setUpdatePolicy(NEVER_UPDATE);
        }

        @Override
        protected void adjustVisibility(Rectangle location) {
        }
    }

    private int availableWidth() {
        Container parent = getParent();
        if (parent != null) {
            Insets insets = parent.getInsets();
            int width = parent.getWidth() - insets.left - insets.right;
            if (width > 0) {
                return Math.max(24, width);
            }
        }
        return Math.max(24, getWidth() > 0 ? getWidth() : FALLBACK_WIDTH);
    }

    @Override
    public Dimension getPreferredSize() {
        int width = availableWidth();
        Dimension previous = getSize();
        computingSize = true;
        try {
            setSize(width, Short.MAX_VALUE);
            Dimension preferred = super.getPreferredSize();
            return new Dimension(width, preferred.height);
        } finally {
            setSize(previous);
            computingSize = false;
        }
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    @Override
    public void setBounds(int x, int y, int width, int height) {
        super.setBounds(x, y, width, height);
        if (!computingSize && width != laidOutWidth) {
            laidOutWidth = width;
            SwingUtilities.invokeLater(this::revalidate);
        }
    }
}
