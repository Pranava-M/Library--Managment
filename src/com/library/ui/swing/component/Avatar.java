package com.library.ui.swing.component;

import com.library.ui.swing.Theme;

import javax.swing.*;
import java.awt.*;

/** A circular initials badge with a colour derived from the person's name. */
public class Avatar extends JComponent {

    private String initials;
    private final int size;

    public Avatar(String initials, int size) {
        this.initials = initials == null ? "?" : initials;
        this.size = size;
        setPreferredSize(new Dimension(size, size));
        setMinimumSize(new Dimension(size, size));
        setMaximumSize(new Dimension(size, size));
    }

    public void setInitials(String value) {
        this.initials = value == null ? "?" : value;
        repaint();
    }

    private Color tone() {
        int hash = Math.abs(initials.hashCode());
        return Theme.SERIES[hash % Theme.SERIES.length];
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Color tone = tone();
        g2.setColor(Theme.soft(tone));
        g2.fillOval(0, 0, size - 1, size - 1);
        g2.setColor(Theme.isDark() ? Theme.blend(tone, Color.WHITE, 0.3f) : tone.darker());
        g2.setFont(Theme.font(Math.max(11, size / 2 - 2), Font.BOLD));
        FontMetrics fm = g2.getFontMetrics();
        int x = (size - fm.stringWidth(initials)) / 2;
        int y = (size + fm.getAscent() - fm.getDescent()) / 2;
        g2.drawString(initials, x, y);
        g2.dispose();
    }
}
