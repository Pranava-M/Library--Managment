package com.library.ui.swing.component;

import com.library.ui.swing.Theme;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** A rounded input with a placeholder and an optional leading icon. */
public class InputField extends JTextField {

    private String placeholder = "";
    private String iconName;

    public InputField() { this("", 0); }

    public InputField(String placeholder, int columns) {
        super(columns);
        this.placeholder = placeholder;
        setOpaque(false);
        setFont(Theme.body());
        setForeground(Theme.text());
        setCaretColor(Theme.PRIMARY);
        setBorder(new Pad(10, 12, 10, 12));
    }

    public InputField icon(String name) {
        this.iconName = name;
        setBorder(new Pad(10, 34, 10, 12));
        return this;
    }

    public InputField placeholder(String text) { this.placeholder = text; return this; }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();

        g2.setColor(isEnabled() ? Theme.surfaceAlt() : Theme.bg());
        g2.fill(new RoundRectangle2D.Double(0, 0, w, h, Theme.RADIUS_SM, Theme.RADIUS_SM));
        g2.setColor(hasFocus() ? Theme.PRIMARY : Theme.border());
        g2.setStroke(new BasicStroke(hasFocus() ? 1.6f : 1f));
        g2.draw(new RoundRectangle2D.Double(0.8, 0.8, w - 1.6, h - 1.6, Theme.RADIUS_SM, Theme.RADIUS_SM));

        if (iconName != null) {
            Icons.of(iconName, 16, hasFocus() ? Theme.PRIMARY : Theme.textFaint())
                    .paintIcon(this, g2, 11, (h - 16) / 2);
        }
        g2.dispose();

        super.paintComponent(g);

        if (getText().isEmpty() && !placeholder.isEmpty()) {
            Graphics2D p = (Graphics2D) g.create();
            p.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            p.setColor(Theme.textFaint());
            p.setFont(getFont());
            Insets in = getInsets();
            FontMetrics fm = p.getFontMetrics();
            p.drawString(placeholder, in.left, (h + fm.getAscent() - fm.getDescent()) / 2);
            p.dispose();
        }
    }

    /** Simple padding border that keeps the rounded background visible. */
    public static class Pad extends AbstractBorder {
        private final Insets insets;
        public Pad(int t, int l, int b, int r) { insets = new Insets(t, l, b, r); }
        @Override public Insets getBorderInsets(Component c) { return insets; }
        @Override public Insets getBorderInsets(Component c, Insets i) { return insets; }
    }
}
