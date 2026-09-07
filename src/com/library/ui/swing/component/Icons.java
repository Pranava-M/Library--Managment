package com.library.ui.swing.component;

import com.library.ui.swing.Theme;

import javax.swing.Icon;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Vector icons drawn with Java2D. Keeping them as code means the project has no
 * image assets to ship and every icon inherits the current theme colour.
 */
public class Icons implements Icon {

    private final String name;
    private final int size;
    private final Color color;
    private final float stroke;

    public Icons(String name, int size, Color color) { this(name, size, color, 1.8f); }

    public Icons(String name, int size, Color color, float stroke) {
        this.name = name;
        this.size = size;
        this.color = color;
        this.stroke = stroke;
    }

    public static Icon of(String name, int size, Color color) { return new Icons(name, size, color); }

    @Override public int getIconWidth() { return size; }

    @Override public int getIconHeight() { return size; }

    @Override public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.translate(x, y);
        double s = size / 24.0;
        g2.scale(s, s);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        draw(g2);
        g2.dispose();
    }

    private void draw(Graphics2D g) {
        switch (name) {
            case "dashboard" -> {
                g.draw(new RoundRectangle2D.Double(3, 3, 8, 8, 2, 2));
                g.draw(new RoundRectangle2D.Double(13, 3, 8, 5, 2, 2));
                g.draw(new RoundRectangle2D.Double(13, 10, 8, 11, 2, 2));
                g.draw(new RoundRectangle2D.Double(3, 13, 8, 8, 2, 2));
            }
            case "book" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(4, 4); p.lineTo(4, 20); p.curveTo(4, 18.5, 6, 18, 12, 18);
                p.lineTo(12, 5); p.curveTo(8, 4, 6, 4, 4, 4); p.closePath();
                g.draw(p);
                Path2D q = new Path2D.Double();
                q.moveTo(20, 4); q.lineTo(20, 20); q.curveTo(20, 18.5, 18, 18, 12, 18);
                q.lineTo(12, 5); q.curveTo(16, 4, 18, 4, 20, 4); q.closePath();
                g.draw(q);
            }
            case "users" -> {
                g.draw(new Ellipse2D.Double(5, 4, 7, 7));
                g.draw(arc(2.5, 13.5, 12, 9));
                g.draw(new Ellipse2D.Double(14.5, 5.5, 5.5, 5.5));
                ln(g, 17, 14, 21, 18);
            }
            case "swap" -> {
                ln(g, 3, 8, 17, 8);
                ln(g, 14, 5, 17, 8);
                ln(g, 14, 11, 17, 8);
                ln(g, 21, 16, 7, 16);
                ln(g, 10, 13, 7, 16);
                ln(g, 10, 19, 7, 16);
            }
            case "bookmark" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(6, 3); p.lineTo(18, 3); p.lineTo(18, 21); p.lineTo(12, 16); p.lineTo(6, 21); p.closePath();
                g.draw(p);
            }
            case "rupee" -> {
                ln(g, 7, 4, 17, 4);
                ln(g, 7, 8.5, 17, 8.5);
                g.draw(arc(7, 4, 7, 9));
                ln(g, 7, 13, 12, 13);
                ln(g, 12, 13, 17, 21);
            }
            case "chart" -> {
                ln(g, 4, 20, 20, 20);
                g.draw(new RoundRectangle2D.Double(5.5, 12, 3.5, 6, 1, 1));
                g.draw(new RoundRectangle2D.Double(10.5, 7, 3.5, 11, 1, 1));
                g.draw(new RoundRectangle2D.Double(15.5, 10, 3.5, 8, 1, 1));
            }
            case "gear" -> {
                g.draw(new Ellipse2D.Double(9, 9, 6, 6));
                for (int i = 0; i < 8; i++) {
                    double a = Math.toRadians(i * 45);
                    double x1 = 12 + Math.cos(a) * 8.2, y1 = 12 + Math.sin(a) * 8.2;
                    double x2 = 12 + Math.cos(a) * 10.4, y2 = 12 + Math.sin(a) * 10.4;
                    g.draw(new java.awt.geom.Line2D.Double(x1, y1, x2, y2));
                }
                g.draw(new Ellipse2D.Double(3.5, 3.5, 17, 17));
            }
            case "bell" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(6, 17); p.lineTo(18, 17); p.lineTo(16.5, 14.5); p.lineTo(16.5, 10);
                p.curveTo(16.5, 6.5, 14.5, 5, 12, 5);
                p.curveTo(9.5, 5, 7.5, 6.5, 7.5, 10);
                p.lineTo(7.5, 14.5); p.closePath();
                g.draw(p);
                g.draw(arc(10, 17.5, 4, 4));
                ln(g, 12, 3, 12, 5);
            }
            case "search" -> {
                g.draw(new Ellipse2D.Double(4, 4, 12, 12));
                ln(g, 15, 15, 20, 20);
            }
            case "plus" -> { ln(g, 12, 5, 12, 19); ln(g, 5, 12, 19, 12); }
            case "minus" -> ln(g, 5, 12, 19, 12);
            case "check" -> { ln(g, 4, 12.5, 9.5, 18); ln(g, 9.5, 18, 20, 6); }
            case "close" -> { ln(g, 6, 6, 18, 18); ln(g, 18, 6, 6, 18); }
            case "edit" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(4, 20); p.lineTo(4.5, 16); p.lineTo(16, 4.5); p.lineTo(19.5, 8); p.lineTo(8, 19.5); p.closePath();
                g.draw(p);
                ln(g, 14, 6.5, 17.5, 10);
            }
            case "trash" -> {
                ln(g, 4, 6.5, 20, 6.5);
                g.draw(new RoundRectangle2D.Double(6, 6.5, 12, 14, 2, 2));
                ln(g, 9.5, 6.5, 10, 3.5);
                ln(g, 14.5, 6.5, 14, 3.5);
                ln(g, 10, 10, 10, 17);
                ln(g, 14, 10, 14, 17);
            }
            case "logout" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(13, 4); p.lineTo(5, 4); p.lineTo(5, 20); p.lineTo(13, 20);
                g.draw(p);
                ln(g, 10, 12, 20, 12);
                ln(g, 17, 9, 20, 12);
                ln(g, 17, 15, 20, 12);
            }
            case "download" -> {
                ln(g, 12, 3, 12, 15);
                ln(g, 7.5, 10.5, 12, 15);
                ln(g, 16.5, 10.5, 12, 15);
                ln(g, 4, 20, 20, 20);
            }
            case "upload" -> {
                ln(g, 12, 16, 12, 4);
                ln(g, 7.5, 8.5, 12, 4);
                ln(g, 16.5, 8.5, 12, 4);
                ln(g, 4, 20, 20, 20);
            }
            case "refresh" -> {
                g.draw(new java.awt.geom.Arc2D.Double(4, 4, 16, 16, 40, 260, java.awt.geom.Arc2D.OPEN));
                ln(g, 19, 3, 19, 8);
                ln(g, 19, 8, 14, 8);
            }
            case "clock" -> {
                g.draw(new Ellipse2D.Double(3.5, 3.5, 17, 17));
                ln(g, 12, 7, 12, 12);
                ln(g, 12, 12, 16, 14);
            }
            case "alert" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 3.5); p.lineTo(21.5, 20); p.lineTo(2.5, 20); p.closePath();
                g.draw(p);
                ln(g, 12, 9.5, 12, 14.5);
                g.fill(new Ellipse2D.Double(11, 16.2, 2, 2));
            }
            case "shield" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 3); p.lineTo(20, 6); p.lineTo(20, 12);
                p.curveTo(20, 17, 16, 20, 12, 21.5);
                p.curveTo(8, 20, 4, 17, 4, 12);
                p.lineTo(4, 6); p.closePath();
                g.draw(p);
                ln(g, 9, 12, 11.2, 14.3);
                ln(g, 11.2, 14.3, 15.5, 9.5);
            }
            case "moon" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(20, 14.5);
                p.curveTo(13, 17.5, 6.5, 11, 9.5, 4);
                p.curveTo(4, 5.5, 1.5, 12, 5.5, 17);
                p.curveTo(9.5, 22, 18, 20, 20, 14.5);
                p.closePath();
                g.draw(p);
            }
            case "sun" -> {
                g.draw(new Ellipse2D.Double(8, 8, 8, 8));
                for (int i = 0; i < 8; i++) {
                    double a = Math.toRadians(i * 45);
                    g.draw(new java.awt.geom.Line2D.Double(
                            12 + Math.cos(a) * 9, 12 + Math.sin(a) * 9,
                            12 + Math.cos(a) * 11.5, 12 + Math.sin(a) * 11.5));
                }
            }
            case "library" -> {
                ln(g, 3, 20, 21, 20);
                g.draw(new RoundRectangle2D.Double(4.5, 7, 3, 13, 1, 1));
                g.draw(new RoundRectangle2D.Double(9, 4.5, 3, 15.5, 1, 1));
                g.draw(new RoundRectangle2D.Double(13.5, 8.5, 3, 11.5, 1, 1));
                g.draw(new RoundRectangle2D.Double(17.5, 6, 3, 14, 1, 1));
            }
            default -> g.draw(new Ellipse2D.Double(5, 5, 14, 14));
        }
    }

    /** Draws a line using double precision so icon geometry can be expressed naturally. */
    private static void ln(Graphics2D g, double x1, double y1, double x2, double y2) {
        g.draw(new java.awt.geom.Line2D.Double(x1, y1, x2, y2));
    }

    private static Shape arc(double x, double y, double w, double h) {
        return new java.awt.geom.Arc2D.Double(x, y, w, h, 0, 180, java.awt.geom.Arc2D.OPEN);
    }

    /** Convenience for icons that should follow the muted text colour. */
    public static Icon muted(String name, int size) { return of(name, size, Theme.textMuted()); }
}
