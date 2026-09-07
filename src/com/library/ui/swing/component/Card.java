package com.library.ui.swing.component;

import com.library.ui.swing.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** A rounded surface with a soft drop shadow, the base of every panel in the app. */
public class Card extends JPanel {

    private int radius = Theme.RADIUS;
    private boolean shadow = true;
    private Color fill;
    private Color outline;

    public Card() { this(new BorderLayout()); }

    public Card(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(Theme.PAD, Theme.PAD, Theme.PAD, Theme.PAD));
    }

    public Card radius(int r) { this.radius = r; return this; }

    public Card shadow(boolean s) { this.shadow = s; return this; }

    public Card fill(Color c) { this.fill = c; return this; }

    public Card outline(Color c) { this.outline = c; return this; }

    public Card pad(int top, int left, int bottom, int right) {
        setBorder(BorderFactory.createEmptyBorder(top, left, bottom, right));
        return this;
    }

    protected Color fillColor() { return fill != null ? fill : Theme.surface(); }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        int inset = shadow ? 3 : 0;

        if (shadow && !Theme.isDark()) {
            for (int i = inset; i > 0; i--) {
                g2.setColor(new Color(15, 23, 42, 6));
                g2.fill(new RoundRectangle2D.Double(inset - i, inset - i + 1.5,
                        w - 2.0 * (inset - i), h - 2.0 * (inset - i), radius + i, radius + i));
            }
        }
        g2.setColor(fillColor());
        g2.fill(new RoundRectangle2D.Double(inset, inset, w - 2.0 * inset, h - 2.0 * inset, radius, radius));

        Color line = outline != null ? outline : Theme.border();
        g2.setColor(line);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Double(inset + 0.5, inset + 0.5,
                w - 2.0 * inset - 1, h - 2.0 * inset - 1, radius, radius));
        g2.dispose();
        super.paintComponent(g);
    }
}
