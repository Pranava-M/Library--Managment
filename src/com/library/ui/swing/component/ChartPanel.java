package com.library.ui.swing.component;

import com.library.service.ReportService.Metric;
import com.library.ui.swing.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Bar, horizontal bar, line and donut charts painted with Java2D. Writing them
 * by hand keeps the project free of any charting dependency.
 */
public class ChartPanel extends JComponent {

    public enum Kind { BAR, HBAR, LINE, DONUT }

    private final Kind kind;
    private List<Metric> series = new ArrayList<>();
    private List<Metric> compare = new ArrayList<>();
    private String seriesName = "";
    private String compareName = "";
    private String valueSuffix = "";

    public ChartPanel(Kind kind) {
        this.kind = kind;
        setOpaque(false);
        setPreferredSize(new Dimension(320, 220));
    }

    public ChartPanel data(List<Metric> data) {
        this.series = data == null ? new ArrayList<>() : data;
        repaint();
        return this;
    }

    public ChartPanel compare(List<Metric> data, String name) {
        this.compare = data == null ? new ArrayList<>() : data;
        this.compareName = name;
        repaint();
        return this;
    }

    public ChartPanel name(String name) { this.seriesName = name; return this; }

    public ChartPanel suffix(String s) { this.valueSuffix = s; return this; }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (series.isEmpty()) {
            g2.setFont(Theme.small());
            g2.setColor(Theme.textFaint());
            String msg = "No data yet";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(msg, (getWidth() - fm.stringWidth(msg)) / 2, getHeight() / 2);
            g2.dispose();
            return;
        }

        switch (kind) {
            case BAR -> paintBars(g2);
            case HBAR -> paintHorizontalBars(g2);
            case LINE -> paintLine(g2);
            case DONUT -> paintDonut(g2);
        }
        g2.dispose();
    }

    private double max(List<Metric> list) {
        return list.stream().mapToDouble(Metric::value).max().orElse(1);
    }

    // ------------------------------------------------------------------ bars

    private void paintBars(Graphics2D g) {
        int left = 38, right = 12, top = 14, bottom = 30;
        int w = getWidth() - left - right, h = getHeight() - top - bottom;
        double peak = Math.max(1, Math.max(max(series), compare.isEmpty() ? 0 : max(compare)));
        peak = niceCeiling(peak);

        drawGrid(g, left, top, w, h, peak);

        int slots = series.size();
        double slotWidth = w / (double) slots;
        boolean paired = !compare.isEmpty() && compare.size() == series.size();
        double barWidth = Math.min(paired ? slotWidth * 0.30 : slotWidth * 0.52, 34);

        g.setFont(Theme.tiny());
        for (int i = 0; i < slots; i++) {
            double cx = left + slotWidth * (i + 0.5);
            double v = series.get(i).value();
            double bh = h * (v / peak);
            double x = paired ? cx - barWidth - 2 : cx - barWidth / 2;
            g.setColor(Theme.PRIMARY);
            g.fill(new RoundRectangle2D.Double(x, top + h - bh, barWidth, Math.max(2, bh), 5, 5));

            if (paired) {
                double cv = compare.get(i).value();
                double ch = h * (cv / peak);
                g.setColor(Theme.ACCENT);
                g.fill(new RoundRectangle2D.Double(cx + 2, top + h - ch, barWidth, Math.max(2, ch), 5, 5));
            }

            g.setColor(Theme.textMuted());
            String label = series.get(i).label();
            FontMetrics fm = g.getFontMetrics();
            if (fm.stringWidth(label) > slotWidth) label = label.substring(0, Math.max(1, (int) (slotWidth / 6))) + ".";
            g.drawString(label, (float) (cx - fm.stringWidth(label) / 2.0), getHeight() - 12);
        }
        if (paired) drawLegend(g, left, 2);
    }

    private void paintHorizontalBars(Graphics2D g) {
        int left = 4, right = 46, top = 6, bottom = 6;
        int w = getWidth() - left - right, h = getHeight() - top - bottom;
        double peak = Math.max(1, max(series));
        int rows = series.size();
        double rowHeight = h / (double) rows;
        double barHeight = Math.min(rowHeight * 0.55, 20);

        g.setFont(Theme.tiny());
        FontMetrics fm = g.getFontMetrics();
        for (int i = 0; i < rows; i++) {
            Metric m = series.get(i);
            double y = top + rowHeight * i + (rowHeight - barHeight) / 2;
            double labelWidth = Math.min(140, w * 0.45);

            g.setColor(Theme.text());
            String label = m.label();
            while (fm.stringWidth(label) > labelWidth && label.length() > 4) {
                label = label.substring(0, label.length() - 2) + "\u2026";
            }
            g.drawString(label, left, (float) (y + barHeight / 2 + fm.getAscent() / 2.0 - 1));

            double trackX = left + labelWidth + 8;
            double trackW = w - labelWidth - 8;
            g.setColor(Theme.isDark() ? Theme.surfaceAlt() : new Color(0xEEF1F7));
            g.fill(new RoundRectangle2D.Double(trackX, y, trackW, barHeight, barHeight, barHeight));

            double bw = Math.max(4, trackW * (m.value() / peak));
            g.setColor(Theme.SERIES[i % Theme.SERIES.length]);
            g.fill(new RoundRectangle2D.Double(trackX, y, bw, barHeight, barHeight, barHeight));

            g.setColor(Theme.textMuted());
            String value = trim(m.value()) + valueSuffix;
            g.drawString(value, (float) (trackX + trackW + 6), (float) (y + barHeight / 2 + fm.getAscent() / 2.0 - 1));
        }
    }

    // ------------------------------------------------------------------ line

    private void paintLine(Graphics2D g) {
        int left = 38, right = 14, top = 16, bottom = 30;
        int w = getWidth() - left - right, h = getHeight() - top - bottom;
        double peak = niceCeiling(Math.max(1, Math.max(max(series), compare.isEmpty() ? 0 : max(compare))));

        drawGrid(g, left, top, w, h, peak);
        drawSeriesLine(g, series, Theme.PRIMARY, left, top, w, h, peak, true);
        if (!compare.isEmpty()) drawSeriesLine(g, compare, Theme.ACCENT, left, top, w, h, peak, false);

        g.setFont(Theme.tiny());
        g.setColor(Theme.textMuted());
        FontMetrics fm = g.getFontMetrics();
        int step = Math.max(1, series.size() / 6);
        for (int i = 0; i < series.size(); i += step) {
            double x = left + (series.size() == 1 ? w / 2.0 : w * i / (double) (series.size() - 1));
            String label = series.get(i).label();
            g.drawString(label, (float) (x - fm.stringWidth(label) / 2.0), getHeight() - 12);
        }
        if (!compare.isEmpty()) drawLegend(g, left, 2);
    }

    private void drawSeriesLine(Graphics2D g, List<Metric> data, Color color,
                                int left, int top, int w, int h, double peak, boolean fill) {
        Path2D line = new Path2D.Double();
        Path2D area = new Path2D.Double();
        for (int i = 0; i < data.size(); i++) {
            double x = left + (data.size() == 1 ? w / 2.0 : w * i / (double) (data.size() - 1));
            double y = top + h - h * (data.get(i).value() / peak);
            if (i == 0) { line.moveTo(x, y); area.moveTo(x, top + h); area.lineTo(x, y); }
            else { line.lineTo(x, y); area.lineTo(x, y); }
        }
        if (fill) {
            double lastX = left + w;
            area.lineTo(lastX, top + h);
            area.closePath();
            g.setPaint(new GradientPaint(0, top, Theme.alpha(color, 60), 0, top + h, Theme.alpha(color, 0)));
            g.fill(area);
        }
        g.setColor(color);
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(line);
        for (int i = 0; i < data.size(); i++) {
            double x = left + (data.size() == 1 ? w / 2.0 : w * i / (double) (data.size() - 1));
            double y = top + h - h * (data.get(i).value() / peak);
            g.setColor(Theme.surface());
            g.fill(new Ellipse2D.Double(x - 3.5, y - 3.5, 7, 7));
            g.setColor(color);
            g.setStroke(new BasicStroke(2f));
            g.draw(new Ellipse2D.Double(x - 3.5, y - 3.5, 7, 7));
        }
    }

    // ----------------------------------------------------------------- donut

    private void paintDonut(Graphics2D g) {
        double total = series.stream().mapToDouble(Metric::value).sum();
        if (total <= 0) return;

        int legendWidth = 132;
        int size = Math.min(getHeight() - 12, getWidth() - legendWidth - 12);
        int cx = 8, cy = (getHeight() - size) / 2;
        double angle = 90;

        for (int i = 0; i < series.size(); i++) {
            double extent = -360.0 * (series.get(i).value() / total);
            g.setColor(Theme.SERIES[i % Theme.SERIES.length]);
            g.fill(new Arc2D.Double(cx, cy, size, size, angle, extent, Arc2D.PIE));
            angle += extent;
        }
        int hole = (int) (size * 0.58);
        g.setColor(Theme.surface());
        g.fill(new Ellipse2D.Double(cx + (size - hole) / 2.0, cy + (size - hole) / 2.0, hole, hole));

        g.setColor(Theme.text());
        g.setFont(Theme.h2());
        String centre = trim(total);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(centre, (float) (cx + size / 2.0 - fm.stringWidth(centre) / 2.0), (float) (cy + size / 2.0 + 2));
        g.setFont(Theme.tiny());
        g.setColor(Theme.textMuted());
        FontMetrics fm2 = g.getFontMetrics();
        g.drawString("total", (float) (cx + size / 2.0 - fm2.stringWidth("total") / 2.0), (float) (cy + size / 2.0 + 16));

        int lx = cx + size + 16;
        int ly = Math.max(12, (getHeight() - series.size() * 20) / 2 + 10);
        g.setFont(Theme.tiny());
        for (int i = 0; i < series.size(); i++) {
            g.setColor(Theme.SERIES[i % Theme.SERIES.length]);
            g.fill(new RoundRectangle2D.Double(lx, ly - 8, 9, 9, 3, 3));
            g.setColor(Theme.text());
            String label = series.get(i).label();
            FontMetrics lfm = g.getFontMetrics();
            while (lfm.stringWidth(label) > legendWidth - 46 && label.length() > 4) {
                label = label.substring(0, label.length() - 2) + "\u2026";
            }
            g.drawString(label, lx + 15, ly);
            g.setColor(Theme.textMuted());
            g.drawString(trim(series.get(i).value()), lx + 15 + legendWidth - 44, ly);
            ly += 20;
        }
    }

    // ---------------------------------------------------------------- shared

    private void drawGrid(Graphics2D g, int left, int top, int w, int h, double peak) {
        g.setFont(Theme.tiny());
        FontMetrics fm = g.getFontMetrics();
        g.setStroke(new BasicStroke(1f));
        for (int i = 0; i <= 4; i++) {
            double y = top + h - h * i / 4.0;
            g.setColor(Theme.border());
            g.drawLine(left, (int) y, left + w, (int) y);
            g.setColor(Theme.textFaint());
            String label = trim(peak * i / 4.0);
            g.drawString(label, left - 6 - fm.stringWidth(label), (float) y + 4);
        }
    }

    private void drawLegend(Graphics2D g, int x, int y) {
        g.setFont(Theme.tiny());
        g.setColor(Theme.PRIMARY);
        g.fillRoundRect(x, y, 9, 9, 3, 3);
        g.setColor(Theme.textMuted());
        g.drawString(seriesName, x + 14, y + 9);
        int offset = x + 20 + g.getFontMetrics().stringWidth(seriesName);
        g.setColor(Theme.ACCENT);
        g.fillRoundRect(offset, y, 9, 9, 3, 3);
        g.setColor(Theme.textMuted());
        g.drawString(compareName, offset + 14, y + 9);
    }

    private static double niceCeiling(double value) {
        double magnitude = Math.pow(10, Math.floor(Math.log10(Math.max(1, value))));
        return Math.ceil(value / magnitude) * magnitude;
    }

    private static String trim(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format("%.1f", v);
    }
}
