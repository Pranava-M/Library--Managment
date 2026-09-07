package com.library.ui.swing.component;

import com.library.ui.swing.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** Password input styled to match {@link InputField}. */
public class PasswordField extends JPasswordField {

    private final String placeholder;

    public PasswordField(String placeholder, int columns) {
        super(columns);
        this.placeholder = placeholder;
        setOpaque(false);
        setFont(Theme.body());
        setForeground(Theme.text());
        setCaretColor(Theme.PRIMARY);
        setEchoChar('\u2022');
        setBorder(new InputField.Pad(10, 34, 10, 12));
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        g2.setColor(Theme.surfaceAlt());
        g2.fill(new RoundRectangle2D.Double(0, 0, w, h, Theme.RADIUS_SM, Theme.RADIUS_SM));
        g2.setColor(hasFocus() ? Theme.PRIMARY : Theme.border());
        g2.setStroke(new BasicStroke(hasFocus() ? 1.6f : 1f));
        g2.draw(new RoundRectangle2D.Double(0.8, 0.8, w - 1.6, h - 1.6, Theme.RADIUS_SM, Theme.RADIUS_SM));
        Icons.of("shield", 16, hasFocus() ? Theme.PRIMARY : Theme.textFaint()).paintIcon(this, g2, 11, (h - 16) / 2);
        g2.dispose();

        super.paintComponent(g);

        if (getPassword().length == 0) {
            Graphics2D p = (Graphics2D) g.create();
            p.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            p.setColor(Theme.textFaint());
            p.setFont(getFont());
            FontMetrics fm = p.getFontMetrics();
            p.drawString(placeholder, getInsets().left, (h + fm.getAscent() - fm.getDescent()) / 2);
            p.dispose();
        }
    }
}
