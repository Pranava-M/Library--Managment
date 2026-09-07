package com.library.ui.swing.component;

import com.library.ui.swing.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** A small rounded status badge, used in tables and detail panels. */
public class Pill extends JLabel {

    private Color tone;

    public Pill(String text, Color tone) {
        super(text);
        this.tone = tone;
        setFont(Theme.smallBold());
        setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        setHorizontalAlignment(LEFT);
        setOpaque(false);
    }

    public void set(String text, Color tone) {
        setText(text);
        this.tone = tone;
        repaint();
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        FontMetrics fm = g2.getFontMetrics(getFont());
        int textWidth = fm.stringWidth(getText());
        int w = Math.min(getWidth(), textWidth + 20);
        int h = Math.min(getHeight(), fm.getHeight() + 8);
        int y = (getHeight() - h) / 2;
        g2.setColor(Theme.soft(tone));
        g2.fill(new RoundRectangle2D.Double(0, y, w, h, h, h));
        g2.dispose();
        setForeground(Theme.isDark() ? Theme.blend(tone, Color.WHITE, 0.25f) : tone.darker());
        super.paintComponent(g);
    }
}
