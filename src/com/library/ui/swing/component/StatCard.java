package com.library.ui.swing.component;

import com.library.ui.swing.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** A dashboard tile: icon, headline number, caption and an optional trend note. */
public class StatCard extends Card {

    private final JLabel valueLabel = new JLabel("-");
    private final JLabel captionLabel = new JLabel();
    private final JLabel noteLabel = new JLabel();
    private final String iconName;
    private final Color tone;

    public StatCard(String caption, String iconName, Color tone) {
        super(new BorderLayout(0, 0));
        this.iconName = iconName;
        this.tone = tone;
        pad(16, 18, 16, 18);

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        captionLabel.setText(caption.toUpperCase());
        captionLabel.setFont(Theme.font(11, Font.BOLD));
        captionLabel.setForeground(Theme.textMuted());
        head.add(captionLabel, BorderLayout.WEST);
        head.add(new IconTile(), BorderLayout.EAST);

        valueLabel.setFont(Theme.metric());
        valueLabel.setForeground(Theme.text());
        valueLabel.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));

        noteLabel.setFont(Theme.small());
        noteLabel.setForeground(Theme.textMuted());

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(valueLabel, BorderLayout.CENTER);
        body.add(noteLabel, BorderLayout.SOUTH);

        add(head, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    public StatCard value(String v) { valueLabel.setText(v); return this; }

    public StatCard note(String n) { noteLabel.setText(n); return this; }

    public StatCard noteTone(Color c) { noteLabel.setForeground(c); return this; }

    public void refreshTheme() {
        captionLabel.setForeground(Theme.textMuted());
        valueLabel.setForeground(Theme.text());
        noteLabel.setForeground(Theme.textMuted());
        repaint();
    }

    /** The soft rounded square that holds the icon. */
    private class IconTile extends JComponent {
        IconTile() { setPreferredSize(new Dimension(36, 36)); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.soft(tone));
            g2.fill(new RoundRectangle2D.Double(0, 0, 36, 36, 11, 11));
            Icons.of(iconName, 19, Theme.isDark() ? Theme.blend(tone, Color.WHITE, 0.25f) : tone)
                    .paintIcon(this, g2, 8, 8);
            g2.dispose();
        }
    }
}
