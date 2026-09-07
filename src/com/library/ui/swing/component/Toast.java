package com.library.ui.swing.component;

import com.library.ui.swing.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** A transient message that slides in at the bottom of the window and fades away. */
public class Toast extends JWindow {

    public enum Kind { SUCCESS, ERROR, INFO }

    private final String message;
    private final Kind kind;
    private float opacity = 0f;

    private Toast(Window owner, String message, Kind kind) {
        super(owner);
        this.message = message;
        this.kind = kind;
        setBackground(new Color(0, 0, 0, 0));
        Panel panel = new Panel();
        setContentPane(panel);
        pack();
    }

    public static void show(Component parent, String message, Kind kind) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        if (owner == null) return;
        Toast toast = new Toast(owner, message, kind);
        int x = owner.getX() + (owner.getWidth() - toast.getWidth()) / 2;
        int y = owner.getY() + owner.getHeight() - toast.getHeight() - 46;
        toast.setLocation(x, y);
        toast.setVisible(true);
        toast.animate();
    }

    public static void success(Component parent, String message) { show(parent, message, Kind.SUCCESS); }
    public static void error(Component parent, String message) { show(parent, message, Kind.ERROR); }
    public static void info(Component parent, String message) { show(parent, message, Kind.INFO); }

    private void animate() {
        Timer fadeIn = new Timer(16, null);
        fadeIn.addActionListener(e -> {
            opacity = Math.min(1f, opacity + 0.12f);
            setOpacity(opacity);
            if (opacity >= 1f) {
                fadeIn.stop();
                Timer hold = new Timer(2600, ev -> fadeOut());
                hold.setRepeats(false);
                hold.start();
            }
        });
        fadeIn.start();
    }

    private void fadeOut() {
        Timer out = new Timer(16, null);
        out.addActionListener(e -> {
            opacity = Math.max(0f, opacity - 0.08f);
            setOpacity(opacity);
            if (opacity <= 0f) {
                out.stop();
                dispose();
            }
        });
        out.start();
    }

    private Color tone() {
        return switch (kind) {
            case SUCCESS -> Theme.SUCCESS;
            case ERROR -> Theme.DANGER;
            case INFO -> Theme.PRIMARY;
        };
    }

    private String iconName() {
        return switch (kind) {
            case SUCCESS -> "check";
            case ERROR -> "alert";
            case INFO -> "bell";
        };
    }

    /** The visible body of the toast. */
    private class Panel extends JPanel {
        Panel() {
            setOpaque(false);
            setLayout(new BorderLayout(10, 0));
            setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 22));
            JLabel icon = new JLabel(Icons.of(iconName(), 18, Color.WHITE));
            JLabel text = new JLabel(message);
            text.setFont(Theme.bodyBold());
            text.setForeground(Color.WHITE);
            add(icon, BorderLayout.WEST);
            add(text, BorderLayout.CENTER);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.blend(tone(), Color.BLACK, 0.18f));
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 12, 12));
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
