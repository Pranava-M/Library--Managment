package com.library.ui.swing.component;

import com.library.ui.swing.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/** A flat button with hover and press states, in four visual weights. */
public class Btn extends JButton {

    public enum Style { PRIMARY, SECONDARY, GHOST, DANGER, SUCCESS }

    private Style style;
    private String iconName;
    private boolean hover;
    private boolean pressed;
    private int radius = Theme.RADIUS_SM;

    public Btn(String text, Style style) { this(text, style, null); }

    public Btn(String text, Style style, String iconName) {
        super(text);
        this.style = style;
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(Theme.bodyBold());
        setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        setIconTextGap(8);
        this.iconName = iconName;
        if (iconName != null) setIcon(Icons.of(iconName, 16, foreground()));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { hover = false; pressed = false; repaint(); }
            @Override public void mousePressed(MouseEvent e) { pressed = true; repaint(); }
            @Override public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
        });
        Theme.onChange(this::refresh);
    }

    public static Btn primary(String text, String icon) { return new Btn(text, Style.PRIMARY, icon); }
    public static Btn secondary(String text, String icon) { return new Btn(text, Style.SECONDARY, icon); }
    public static Btn ghost(String text, String icon) { return new Btn(text, Style.GHOST, icon); }
    public static Btn danger(String text, String icon) { return new Btn(text, Style.DANGER, icon); }
    public static Btn success(String text, String icon) { return new Btn(text, Style.SUCCESS, icon); }

    public Btn compact() {
        setBorder(BorderFactory.createEmptyBorder(6, 11, 6, 11));
        setFont(Theme.smallBold());
        return this;
    }

    public Btn radius(int r) { this.radius = r; return this; }

    public void setStyle(Style s) { this.style = s; refresh(); }

    private void refresh() {
        if (iconName != null) setIcon(Icons.of(iconName, 16, foreground()));
        repaint();
    }

    private Color base() {
        return switch (style) {
            case PRIMARY -> Theme.PRIMARY;
            case DANGER -> Theme.DANGER;
            case SUCCESS -> Theme.SUCCESS;
            case SECONDARY -> Theme.surface();
            case GHOST -> new Color(0, 0, 0, 0);
        };
    }

    private Color foreground() {
        if (!isEnabled()) return Theme.textFaint();
        return switch (style) {
            case PRIMARY, DANGER, SUCCESS -> Color.WHITE;
            case SECONDARY, GHOST -> Theme.text();
        };
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        Color c = base();

        if (isEnabled()) {
            if (pressed) c = Theme.blend(c, Color.BLACK, style == Style.GHOST ? 0.0f : 0.16f);
            else if (hover) c = Theme.blend(c, Color.BLACK, style == Style.GHOST ? 0.0f : 0.08f);
        } else {
            c = Theme.blend(c, Theme.bg(), 0.55f);
        }

        if (style == Style.GHOST) {
            if (hover && isEnabled()) {
                g2.setColor(Theme.isDark() ? new Color(255, 255, 255, 22) : new Color(15, 23, 42, 12));
                g2.fill(new RoundRectangle2D.Double(0, 0, w, h, radius, radius));
            }
        } else {
            g2.setColor(c);
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, radius, radius));
            if (style == Style.SECONDARY) {
                g2.setColor(Theme.border());
                g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1.0, h - 1.0, radius, radius));
            }
        }

        setForeground(foreground());
        g2.dispose();
        super.paintComponent(g);
    }
}
