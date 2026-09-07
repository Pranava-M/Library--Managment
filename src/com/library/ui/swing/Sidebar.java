package com.library.ui.swing;

import com.library.model.Permission;
import com.library.model.Session;
import com.library.ui.swing.component.Icons;
import com.library.ui.swing.component.Ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The fixed left navigation rail. Items appear only if the role may use them. */
public class Sidebar extends JPanel {

    /** One navigation destination. */
    public record Item(String id, String label, String icon, Permission permission) { }

    private final List<NavButton> buttons = new ArrayList<>();
    private final Consumer<String> onSelect;

    public Sidebar(Session session, List<Item> items, Consumer<String> onSelect) {
        this.onSelect = onSelect;
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(Theme.SIDEBAR_WIDTH, 0));
        setBackground(Theme.sidebar());

        add(buildBrand(), BorderLayout.NORTH);

        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setBorder(BorderFactory.createEmptyBorder(6, 12, 12, 12));

        for (Item item : items) {
            if (item.permission() != null && !session.can(item.permission())) continue;
            NavButton b = new NavButton(item);
            buttons.add(b);
            nav.add(b);
            nav.add(Box.createRigidArea(new Dimension(0, 3)));
        }
        nav.add(Box.createVerticalGlue());

        JScrollPane scroll = Ui.scroll(nav);
        scroll.setOpaque(false);
        add(scroll, BorderLayout.CENTER);
        add(buildFooter(session), BorderLayout.SOUTH);
    }

    private JPanel buildBrand() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(20, 18, 16, 12));
        JLabel logo = new JLabel(Icons.of("library", 24, new Color(0x8AB4F8)));
        JLabel name = new JLabel("Athenaeum");
        name.setFont(Theme.font(17, Font.BOLD));
        name.setForeground(Color.WHITE);
        p.add(logo);
        p.add(name);
        return p;
    }

    private JPanel buildFooter(Session session) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(10, 16, 16, 16));
        JLabel version = new JLabel("v2.0  \u00b7  " + session.getRole().label());
        version.setFont(Theme.tiny());
        version.setForeground(new Color(0x7C8AA5));
        p.add(version, BorderLayout.SOUTH);
        return p;
    }

    public void select(String id) {
        for (NavButton b : buttons) b.setActive(b.item.id().equals(id));
        repaint();
    }

    /** Returns the id of the first visible item, used as the landing page. */
    public String firstId() {
        return buttons.isEmpty() ? null : buttons.get(0).item.id();
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setPaint(new GradientPaint(0, 0, Theme.sidebar(), 0, getHeight(),
                Theme.blend(Theme.sidebar(), Color.BLACK, 0.25f)));
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
    }

    /** A single navigation row with hover and active states. */
    private class NavButton extends JComponent {
        private final Item item;
        private boolean active;
        private boolean hover;

        NavButton(Item item) {
            this.item = item;
            setPreferredSize(new Dimension(0, 40));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(LEFT_ALIGNMENT);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) { onSelect.accept(item.id()); }
            });
        }

        void setActive(boolean value) { this.active = value; }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();

            if (active) {
                g2.setColor(Theme.PRIMARY);
                g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 10, 10));
            } else if (hover) {
                g2.setColor(new Color(255, 255, 255, 20));
                g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 10, 10));
            }

            Color fg = active ? Color.WHITE : Theme.sidebarText();
            Icons.of(item.icon(), 18, fg).paintIcon(this, g2, 13, (h - 18) / 2);
            g2.setColor(fg);
            g2.setFont(active ? Theme.bodyBold() : Theme.body());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(item.label(), 42, (h + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }
}
