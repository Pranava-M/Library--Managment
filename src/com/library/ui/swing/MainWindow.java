package com.library.ui.swing;

import com.library.AppContext;
import com.library.model.*;
import com.library.ui.swing.component.*;
import com.library.ui.swing.page.*;
import com.library.util.Dates;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The application shell: sidebar, top bar and the switchable content area. */
public class MainWindow extends JFrame {

    private final AppContext ctx;
    private final Map<String, Page> pages = new LinkedHashMap<>();
    private final JPanel content = new JPanel(new CardLayout());
    private final JLabel pageTitle = Ui.label("", Theme.h1(), Theme.text());
    private final JLabel pageSubtitle = Ui.muted("");
    private final NotificationBell bell = new NotificationBell();
    private Sidebar sidebar;
    private String currentId;

    public MainWindow(AppContext ctx) {
        this.ctx = ctx;
        setTitle("Athenaeum \u2014 Library Management System");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(1320, 830);
        setMinimumSize(new Dimension(1120, 700));
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        buildUi();
        registerShortcuts();

        ctx.notifier().onChange(() -> SwingUtilities.invokeLater(bell::refresh));

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) { confirmExit(); }
        });
    }

    private void buildUi() {
        Session session = ctx.auth().current();

        pages.put("dashboard", new DashboardPage(ctx, this));
        pages.put("catalogue", new CatalogPage(ctx, this));
        pages.put("members", new MembersPage(ctx, this));
        pages.put("circulation", new CirculationPage(ctx, this));
        pages.put("reservations", new ReservationsPage(ctx, this));
        pages.put("fines", new FinesPage(ctx, this));
        pages.put("reports", new ReportsPage(ctx, this));
        pages.put("settings", new SettingsPage(ctx, this));

        for (Map.Entry<String, Page> e : pages.entrySet()) {
            content.add(wrapScrollable(e.getValue()), e.getKey());
        }
        content.setOpaque(false);

        List<Sidebar.Item> items = List.of(
                new Sidebar.Item("dashboard", "Dashboard", "dashboard", null),
                new Sidebar.Item("catalogue", "Catalogue", "book", Permission.VIEW_CATALOGUE),
                new Sidebar.Item("members", "Members", "users", Permission.VIEW_MEMBERS),
                new Sidebar.Item("circulation", "Circulation", "swap", Permission.ISSUE_LOAN),
                new Sidebar.Item("reservations", "Reservations", "bookmark", Permission.PLACE_RESERVATION),
                new Sidebar.Item("fines", "Fines", "rupee", Permission.VIEW_CATALOGUE),
                new Sidebar.Item("reports", "Reports", "chart", Permission.VIEW_REPORTS),
                new Sidebar.Item("settings", "Settings", "gear", null));

        sidebar = new Sidebar(session, items, this::show);

        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(Theme.bg());
        right.add(buildTopBar(session), BorderLayout.NORTH);
        JPanel padded = Ui.transparent(new BorderLayout());
        padded.setBorder(BorderFactory.createEmptyBorder(Theme.GAP, Theme.GAP, Theme.GAP, Theme.GAP));
        padded.add(content, BorderLayout.CENTER);
        right.add(padded, BorderLayout.CENTER);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.bg());
        root.add(sidebar, BorderLayout.WEST);
        root.add(right, BorderLayout.CENTER);
        setContentPane(root);

        show("dashboard");
    }

    private JScrollPane wrapScrollable(Page page) {
        JScrollPane sp = Ui.scroll(page);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return sp;
    }

    private JPanel buildTopBar(Session session) {
        JPanel bar = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(Theme.surface());
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(Theme.border());
                g.fillRect(0, getHeight() - 1, getWidth(), 1);
            }
        };
        bar.setPreferredSize(new Dimension(0, Theme.TOPBAR_HEIGHT));
        bar.setBorder(BorderFactory.createEmptyBorder(0, Theme.GAP + 4, 0, Theme.GAP));

        JPanel titles = Ui.transparent(null);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        pageTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        pageSubtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        titles.add(Box.createVerticalGlue());
        titles.add(pageTitle);
        titles.add(Box.createRigidArea(new Dimension(0, 2)));
        titles.add(pageSubtitle);
        titles.add(Box.createVerticalGlue());

        InputField quickSearch = new InputField("Search the catalogue   (Ctrl+K)", 22).icon("search");
        quickSearch.addActionListener(e -> {
            show("catalogue");
            ((CatalogPage) pages.get("catalogue")).searchFor(quickSearch.getText());
            quickSearch.setText("");
        });

        Btn themeToggle = Btn.ghost("", Theme.isDark() ? "sun" : "moon");
        themeToggle.setToolTipText("Switch between light and dark");
        themeToggle.addActionListener(e -> {
            Theme.toggle();
            Theme.applyGlobalDefaults();
            SwingUtilities.updateComponentTreeUI(this);
            rebuild();
        });

        JPanel user = Ui.transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        Avatar avatar = new Avatar(session.getMember().getInitials(), 36);
        JPanel who = Ui.transparent(null);
        who.setLayout(new BoxLayout(who, BoxLayout.Y_AXIS));
        JLabel name = Ui.label(session.getMember().getFullName(), Theme.smallBold(), Theme.text());
        JLabel role = Ui.label(session.getRole().label(), Theme.tiny(), Theme.textMuted());
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        role.setAlignmentX(Component.LEFT_ALIGNMENT);
        who.add(name);
        who.add(role);

        Btn signOut = Btn.ghost("", "logout");
        signOut.setToolTipText("Sign out");
        signOut.addActionListener(e -> signOut());

        user.add(quickSearch);
        user.add(bell);
        user.add(themeToggle);
        user.add(avatar);
        user.add(who);
        user.add(signOut);

        bar.add(titles, BorderLayout.WEST);
        bar.add(user, BorderLayout.EAST);
        return bar;
    }

    private void registerShortcuts() {
        JRootPane root = getRootPane();
        bind(root, KeyEvent.VK_1, "nav1", () -> show("dashboard"));
        bind(root, KeyEvent.VK_2, "nav2", () -> show("catalogue"));
        bind(root, KeyEvent.VK_3, "nav3", () -> show("members"));
        bind(root, KeyEvent.VK_4, "nav4", () -> show("circulation"));
        bind(root, KeyEvent.VK_5, "nav5", () -> show("reservations"));
        bind(root, KeyEvent.VK_6, "nav6", () -> show("fines"));
        bind(root, KeyEvent.VK_7, "nav7", () -> show("reports"));
        bind(root, KeyEvent.VK_R, "refresh", this::refreshCurrent);
    }

    private void bind(JRootPane root, int key, String name, Runnable action) {
        KeyStroke stroke = KeyStroke.getKeyStroke(key, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx());
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(stroke, name);
        root.getActionMap().put(name, new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { action.run(); }
        });
    }

    /** Switches the visible page, refreshing its data first. */
    public void show(String id) {
        Page page = pages.get(id);
        if (page == null) return;
        currentId = id;
        page.refresh();
        pageTitle.setText(page.title());
        pageSubtitle.setText(page.subtitle());
        ((CardLayout) content.getLayout()).show(content, id);
        sidebar.select(id);
        bell.refresh();
    }

    public void refreshCurrent() {
        ctx.circulation().refreshOverdueState();
        if (currentId != null) show(currentId);
        toast("Data refreshed", Toast.Kind.INFO);
    }

    /** Re-runs the whole layout, used after a theme change. */
    private void rebuild() {
        getContentPane().removeAll();
        pages.clear();
        content.removeAll();
        buildUi();
        revalidate();
        repaint();
    }

    public void toast(String message, Toast.Kind kind) {
        Toast.show(getRootPane(), message, kind);
    }

    public AppContext context() { return ctx; }

    private void signOut() {
        int choice = JOptionPane.showConfirmDialog(this, "Sign out of Athenaeum?",
                "Confirm", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) return;
        ctx.auth().logout();
        ctx.shutdown();
        dispose();
        new LoginWindow(ctx).setVisible(true);
    }

    private void confirmExit() {
        int choice = JOptionPane.showConfirmDialog(this, "Close the application?",
                "Confirm", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            ctx.shutdown();
            System.exit(0);
        }
    }

    /** The bell in the top bar, with an unread counter and a dropdown list. */
    private class NotificationBell extends JComponent {

        NotificationBell() {
            setPreferredSize(new Dimension(38, 38));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Notifications");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { openPopup(); }
            });
        }

        void refresh() { repaint(); }

        private void openPopup() {
            JPopupMenu menu = new JPopupMenu();
            menu.setBorder(BorderFactory.createLineBorder(Theme.border()));
            menu.setBackground(Theme.surface());

            List<Notification> latest = ctx.notifier().latest(8);
            if (latest.isEmpty()) {
                JMenuItem empty = new JMenuItem("Nothing to show");
                empty.setEnabled(false);
                menu.add(empty);
            } else {
                for (Notification n : latest) {
                    JPanel item = Ui.transparent(new BorderLayout(8, 0));
                    item.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 14));
                    item.add(new JLabel(Icons.of(iconFor(n.getType()), 16, toneFor(n.getType()))), BorderLayout.WEST);
                    JPanel text = Ui.transparent(null);
                    text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
                    JLabel t = Ui.label(n.getTitle(), n.isRead() ? Theme.small() : Theme.smallBold(), Theme.text());
                    JLabel s = Ui.label(Dates.format(n.getCreatedAt()), Theme.tiny(), Theme.textFaint());
                    t.setAlignmentX(Component.LEFT_ALIGNMENT);
                    s.setAlignmentX(Component.LEFT_ALIGNMENT);
                    text.add(t);
                    text.add(s);
                    item.add(text, BorderLayout.CENTER);
                    menu.add(item);
                }
                menu.addSeparator();
                JMenuItem markAll = new JMenuItem("Mark all as read");
                markAll.addActionListener(e -> {
                    ctx.notifier().markAllRead();
                    refresh();
                });
                menu.add(markAll);
            }
            menu.show(this, -240, getHeight() + 4);
        }

        private String iconFor(NotificationType type) {
            return switch (type) {
                case OVERDUE -> "alert";
                case DUE_SOON -> "clock";
                case RESERVATION_READY -> "bookmark";
                case FINE -> "rupee";
                case MEMBERSHIP -> "users";
                case SYSTEM -> "bell";
            };
        }

        private Color toneFor(NotificationType type) {
            return switch (type) {
                case OVERDUE -> Theme.DANGER;
                case DUE_SOON -> Theme.WARNING;
                case RESERVATION_READY -> Theme.ACCENT;
                case FINE -> Theme.VIOLET;
                default -> Theme.PRIMARY;
            };
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Icons.of("bell", 20, Theme.textMuted()).paintIcon(this, g2, 9, 9);
            long unread = ctx.notifier().unreadCount();
            if (unread > 0) {
                String badge = unread > 9 ? "9+" : String.valueOf(unread);
                g2.setColor(Theme.DANGER);
                g2.fill(new RoundRectangle2D.Double(21, 5, 15, 15, 15, 15));
                g2.setColor(Color.WHITE);
                g2.setFont(Theme.font(9, Font.BOLD));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(badge, 28.5f - fm.stringWidth(badge) / 2f, 16f);
            }
            g2.dispose();
        }
    }
}
