package com.library.ui.swing.component;

import com.library.ui.swing.Theme;

import javax.swing.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** Small factory methods that keep every screen visually consistent. */
public final class Ui {

    private Ui() { }

    public static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    public static JLabel title(String text) { return label(text, Theme.h1(), Theme.text()); }

    public static JLabel heading(String text) { return label(text, Theme.h2(), Theme.text()); }

    public static JLabel muted(String text) { return label(text, Theme.small(), Theme.textMuted()); }

    public static JLabel body(String text) { return label(text, Theme.body(), Theme.text()); }

    public static JLabel fieldLabel(String text) {
        JLabel l = label(text, Theme.smallBold(), Theme.textMuted());
        l.setBorder(BorderFactory.createEmptyBorder(0, 2, 5, 0));
        return l;
    }

    public static JPanel transparent(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    public static JPanel row(int gap, Component... children) {
        JPanel p = transparent(new FlowLayout(FlowLayout.LEFT, gap, 0));
        for (Component c : children) p.add(c);
        return p;
    }

    public static JPanel rowRight(int gap, Component... children) {
        JPanel p = transparent(new FlowLayout(FlowLayout.RIGHT, gap, 0));
        for (Component c : children) p.add(c);
        return p;
    }

    public static JPanel column(int gap, Component... children) {
        JPanel p = transparent(new GridLayout(0, 1, 0, gap));
        for (Component c : children) p.add(c);
        return p;
    }

    public static Component gap(int width, int height) {
        return Box.createRigidArea(new Dimension(width, height));
    }

    /** A labelled form field stacked vertically. */
    public static JPanel field(String caption, JComponent input) {
        JPanel p = transparent(new BorderLayout(0, 0));
        p.add(fieldLabel(caption), BorderLayout.NORTH);
        p.add(input, BorderLayout.CENTER);
        return p;
    }

    public static JComboBox<String> combo(String... items) {
        JComboBox<String> box = new JComboBox<>(items);
        styleCombo(box);
        return box;
    }

    public static <T> void styleCombo(JComboBox<T> box) {
        box.setFont(Theme.body());
        box.setBackground(Theme.surfaceAlt());
        box.setForeground(Theme.text());
        box.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        box.setFocusable(false);
        ((JComponent) box.getRenderer()).setOpaque(true);
    }

    public static JCheckBox checkbox(String text) {
        JCheckBox c = new JCheckBox(text);
        c.setOpaque(false);
        c.setFont(Theme.body());
        c.setForeground(Theme.text());
        c.setFocusPainted(false);
        return c;
    }

    /** A styled scroll pane with a slim, themed scrollbar. */
    public static JScrollPane scroll(Component view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        slimBar(sp.getVerticalScrollBar());
        slimBar(sp.getHorizontalScrollBar());
        return sp;
    }

    private static void slimBar(JScrollBar bar) {
        bar.setUI(new BasicScrollBarUI() {
            @Override protected void configureScrollBarColors() {
                thumbColor = Theme.isDark() ? new Color(0x3A465C) : new Color(0xCBD5E1);
                trackColor = new Color(0, 0, 0, 0);
            }
            @Override protected JButton createDecreaseButton(int o) { return zeroButton(); }
            @Override protected JButton createIncreaseButton(int o) { return zeroButton(); }
            @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) { }
            @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(thumbColor);
                g2.fill(new RoundRectangle2D.Double(r.x + 2.0, r.y + 2.0, r.width - 4.0, r.height - 4.0, 6, 6));
                g2.dispose();
            }
            private JButton zeroButton() {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0, 0));
                return b;
            }
        });
        bar.setOpaque(false);
        bar.setPreferredSize(new Dimension(10, 10));
    }

    /** Applies the house table style: no grid, zebra rows, soft header. */
    public static JTable table(TableModel model) {
        JTable table = new JTable(model) {
            @Override public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                Component c = super.prepareRenderer(renderer, row, column);
                if (!isRowSelected(row)) {
                    c.setBackground(row % 2 == 0 ? Theme.surface() : Theme.rowAlt());
                    c.setForeground(Theme.text());
                } else {
                    c.setBackground(Theme.selection());
                    c.setForeground(Theme.text());
                }
                if (c instanceof JComponent jc) {
                    jc.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                }
                return c;
            }
        };
        table.setRowHeight(Theme.ROW_HEIGHT);
        table.setFont(Theme.body());
        table.setForeground(Theme.text());
        table.setBackground(Theme.surface());
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(Theme.selection());
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setReorderingAllowed(false);

        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(0, 38));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean sel,
                                                                    boolean focus, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, value, sel, focus, row, col);
                l.setFont(Theme.font(11, Font.BOLD));
                l.setForeground(Theme.textMuted());
                l.setBackground(Theme.surfaceAlt());
                l.setOpaque(true);
                l.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                return l;
            }
        });
        return table;
    }

    /** Renders a status value as a coloured pill inside a table cell. */
    public static TableCellRenderer pillRenderer(java.util.function.Function<Object, Color> toneOf) {
        return (table, value, selected, focus, row, col) -> {
            String text = value == null ? "" : value.toString();
            Pill pill = new Pill(text, toneOf.apply(value));
            pill.setOpaque(true);
            pill.setBackground(selected ? Theme.selection() : (row % 2 == 0 ? Theme.surface() : Theme.rowAlt()));
            pill.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            return pill;
        };
    }

    /** Right aligned renderer for numeric and currency columns. */
    public static TableCellRenderer rightRenderer() {
        DefaultTableCellRenderer r = new DefaultTableCellRenderer();
        r.setHorizontalAlignment(SwingConstants.RIGHT);
        return r;
    }

    public static void setColumnWidths(JTable table, int... widths) {
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    /** A thin horizontal rule. */
    public static JComponent divider() {
        JPanel p = new JPanel();
        p.setPreferredSize(new Dimension(1, 1));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        p.setBackground(Theme.border());
        return p;
    }

    /** A card with a heading, an optional action on the right and a body. */
    public static Card panel(String heading, Component body, Component action) {
        Card card = new Card(new BorderLayout(0, 14));
        JPanel head = transparent(new BorderLayout());
        head.add(heading(heading), BorderLayout.WEST);
        if (action != null) head.add(action, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }
}
