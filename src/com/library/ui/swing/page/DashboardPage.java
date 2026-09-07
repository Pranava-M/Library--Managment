package com.library.ui.swing.page;

import com.library.AppContext;
import com.library.model.*;
import com.library.service.ReportService;
import com.library.ui.swing.MainWindow;
import com.library.ui.swing.Page;
import com.library.ui.swing.Theme;
import com.library.ui.swing.component.*;
import com.library.util.Dates;
import com.library.util.Money;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/** Landing screen: headline numbers, trend charts and the two urgent worklists. */
public class DashboardPage extends Page {

    private final JPanel body = Ui.transparent(new BorderLayout(0, Theme.GAP));

    public DashboardPage(AppContext ctx, MainWindow window) {
        super(ctx, window);
        add(body, BorderLayout.CENTER);
    }

    @Override public String title() { return "Dashboard"; }

    @Override public String subtitle() {
        return "Overview for " + Dates.format(Dates.today());
    }

    @Override public void refresh() {
        body.removeAll();
        ctx.circulation().refreshOverdueState();
        ReportService.Kpis k = ctx.reports().kpis();

        body.add(buildKpiRow(k), BorderLayout.NORTH);

        JPanel middle = Ui.transparent(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.insets = new Insets(0, 0, Theme.GAP, Theme.GAP);
        c.gridy = 0;
        c.weighty = 1;

        c.gridx = 0; c.weightx = 0.60;
        middle.add(buildTrendCard(), c);
        c.gridx = 1; c.weightx = 0.40; c.insets = new Insets(0, 0, Theme.GAP, 0);
        middle.add(buildGenreCard(), c);

        c.gridy = 1;
        c.gridx = 0; c.weightx = 0.60; c.insets = new Insets(0, 0, Theme.GAP, Theme.GAP);
        middle.add(buildOverdueCard(), c);
        c.gridx = 1; c.weightx = 0.40; c.insets = new Insets(0, 0, Theme.GAP, 0);
        middle.add(buildRightColumn(), c);

        body.add(middle, BorderLayout.CENTER);
        body.revalidate();
        body.repaint();
    }

    private JPanel buildKpiRow(ReportService.Kpis k) {
        JPanel row = Ui.transparent(new GridLayout(1, 5, Theme.GAP, 0));
        row.setPreferredSize(new Dimension(0, 124));

        row.add(new StatCard("Titles in catalogue", "book", Theme.PRIMARY)
                .value(String.valueOf(k.titles()))
                .note(k.totalCopies() + " copies \u00b7 " + k.availableCopies() + " on shelf"));

        row.add(new StatCard("Active members", "users", Theme.TEAL)
                .value(String.valueOf(k.activeMembers()))
                .note(k.members() + " registered in total"));

        row.add(new StatCard("Books on loan", "swap", Theme.ACCENT)
                .value(String.valueOf(k.openLoans()))
                .note(String.format("%.0f%% of stock in circulation", ctx.reports().utilisationRate())));

        StatCard overdue = new StatCard("Overdue", "alert", Theme.DANGER)
                .value(String.valueOf(k.overdueLoans()))
                .note(k.overdueLoans() == 0 ? "Nothing outstanding" : "Needs follow-up today");
        if (k.overdueLoans() > 0) overdue.noteTone(Theme.DANGER);
        row.add(overdue);

        row.add(new StatCard("Fines outstanding", "rupee", Theme.WARNING)
                .value(Money.format(k.outstandingFines()))
                .note(Money.format(k.collectedThisMonth()) + " collected this month"));

        return row;
    }

    private Card buildTrendCard() {
        ChartPanel chart = new ChartPanel(ChartPanel.Kind.LINE)
                .data(ctx.reports().circulationTrend(6))
                .name("Issued");
        chart.compare(ctx.reports().returnTrend(6), "Returned");
        chart.setPreferredSize(new Dimension(400, 250));
        return Ui.panel("Circulation over the last six months", chart,
                Ui.muted("Issued against returned, by month"));
    }

    private Card buildGenreCard() {
        ChartPanel chart = new ChartPanel(ChartPanel.Kind.DONUT).data(ctx.reports().genreDistribution());
        chart.setPreferredSize(new Dimension(320, 250));
        return Ui.panel("Collection by genre", chart, null);
    }

    private Card buildOverdueCard() {
        List<Loan> overdue = ctx.circulation().overdueLoans();
        String[] columns = { "Loan", "Title", "Member", "Due", "Days late", "Fine" };
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Loan l : overdue.stream().limit(8).toList()) {
            model.addRow(new Object[] {
                    l.getId(),
                    ctx.books().findById(l.getIsbn()).map(Book::getTitle).orElse(l.getIsbn()),
                    ctx.members().findById(l.getMemberId()).map(Member::getFullName).orElse(l.getMemberId()),
                    Dates.format(l.getDueDate()),
                    l.getDaysOverdue(),
                    Money.format(l.getFine())
            });
        }
        JTable table = Ui.table(model);
        Ui.setColumnWidths(table, 90, 240, 170, 110, 80, 90);
        table.getColumnModel().getColumn(4).setCellRenderer(Ui.rightRenderer());
        table.getColumnModel().getColumn(5).setCellRenderer(Ui.rightRenderer());

        JScrollPane scroll = Ui.scroll(table);
        scroll.setPreferredSize(new Dimension(400, 250));

        Btn open = Btn.ghost("View all", "swap").compact();
        open.addActionListener(e -> window.show("circulation"));

        Card card = Ui.panel("Overdue loans (" + overdue.size() + ")", scroll, open);
        if (overdue.isEmpty()) {
            card.removeAll();
            card.add(Ui.heading("Overdue loans"), BorderLayout.NORTH);
            card.add(emptyState("Nothing is overdue", "Every book is either on the shelf or within its due date."),
                    BorderLayout.CENTER);
        }
        return card;
    }

    private JPanel buildRightColumn() {
        JPanel column = Ui.transparent(new GridLayout(2, 1, 0, Theme.GAP));
        column.add(buildTopBooksCard());
        column.add(buildActivityCard());
        return column;
    }

    private Card buildTopBooksCard() {
        ChartPanel chart = new ChartPanel(ChartPanel.Kind.HBAR).data(ctx.reports().topBooks(5));
        chart.setPreferredSize(new Dimension(320, 150));
        return Ui.panel("Most borrowed", chart, null);
    }

    private Card buildActivityCard() {
        JPanel list = Ui.transparent(null);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        List<AuditEntry> entries = ctx.audit().latest(6);
        if (entries.isEmpty()) {
            list.add(Ui.muted("No activity recorded yet."));
        }
        for (AuditEntry a : entries) {
            JPanel rowPanel = Ui.transparent(new BorderLayout(10, 0));
            rowPanel.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
            rowPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
            rowPanel.add(new JLabel(Icons.of(iconForAction(a.getAction()), 15, Theme.textMuted())), BorderLayout.WEST);
            JPanel text = Ui.transparent(null);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            JLabel main = Ui.label(a.getAction() + " \u00b7 " + a.getEntity(), Theme.smallBold(), Theme.text());
            JLabel detail = Ui.label(shorten(a.getDetail(), 52), Theme.tiny(), Theme.textMuted());
            main.setAlignmentX(Component.LEFT_ALIGNMENT);
            detail.setAlignmentX(Component.LEFT_ALIGNMENT);
            text.add(main);
            text.add(detail);
            rowPanel.add(text, BorderLayout.CENTER);
            rowPanel.add(Ui.label(Dates.format(a.getAt()), Theme.tiny(), Theme.textFaint()), BorderLayout.EAST);
            list.add(rowPanel);
        }
        return Ui.panel("Recent activity", list, null);
    }

    private String iconForAction(String action) {
        if (action == null) return "bell";
        return switch (action) {
            case "ISSUE" -> "swap";
            case "RETURN" -> "check";
            case "PAYMENT", "WAIVER" -> "rupee";
            case "CREATE" -> "plus";
            case "DELETE" -> "trash";
            case "UPDATE" -> "edit";
            case "LOGIN", "LOGOUT" -> "logout";
            default -> "bell";
        };
    }

    private String shorten(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "\u2026";
    }

    /** A friendly placeholder shown when a list has nothing in it. */
    static JPanel emptyState(String heading, String detail) {
        JPanel p = Ui.transparent(new GridBagLayout());
        JPanel inner = Ui.transparent(null);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        JLabel icon = new JLabel(Icons.of("check", 30, Theme.SUCCESS));
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel h = Ui.label(heading, Theme.h3(), Theme.text());
        h.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel d = Ui.muted(detail);
        d.setAlignmentX(Component.CENTER_ALIGNMENT);
        inner.add(icon);
        inner.add(Ui.gap(0, 10));
        inner.add(h);
        inner.add(Ui.gap(0, 4));
        inner.add(d);
        p.add(inner);
        return p;
    }
}
