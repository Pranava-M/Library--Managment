package com.library.ui.swing.page;

import com.library.AppContext;
import com.library.service.ReportService;
import com.library.ui.swing.MainWindow;
import com.library.ui.swing.Page;
import com.library.ui.swing.Theme;
import com.library.ui.swing.component.*;
import com.library.util.Money;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;
import java.util.List;

/** Analytics: performance indicators and five charts built from the live data. */
public class ReportsPage extends Page {

    private final JPanel body = Ui.transparent(new BorderLayout(0, Theme.GAP));

    public ReportsPage(AppContext ctx, MainWindow window) {
        super(ctx, window);
        add(body, BorderLayout.CENTER);
    }

    @Override public String title() { return "Reports"; }

    @Override public String subtitle() { return "How the collection and its readers are performing"; }

    @Override public void refresh() {
        body.removeAll();
        ReportService r = ctx.reports();

        JPanel kpis = Ui.transparent(new GridLayout(1, 4, Theme.GAP, 0));
        kpis.setPreferredSize(new Dimension(0, 118));
        kpis.add(new StatCard("Stock utilisation", "chart", Theme.PRIMARY)
                .value(String.format("%.0f%%", r.utilisationRate())).note("Copies currently on loan"));
        kpis.add(new StatCard("On-time returns", "check", Theme.SUCCESS)
                .value(String.format("%.0f%%", r.onTimeReturnRate())).note("Of all closed loans"));
        kpis.add(new StatCard("Average loan length", "clock", Theme.ACCENT)
                .value(String.format("%.1f days", r.averageLoanDurationDays())).note("Issue to return"));
        kpis.add(new StatCard("Collection value", "rupee", Theme.WARNING)
                .value(Money.format(r.collectionValue())).note("Replacement cost of all copies"));
        body.add(kpis, BorderLayout.NORTH);

        JPanel grid = Ui.transparent(new GridLayout(2, 2, Theme.GAP, Theme.GAP));
        grid.add(chartCard("Issues and returns by month",
                new ChartPanel(ChartPanel.Kind.LINE).data(r.circulationTrend(6)).name("Issued")
                        .compare(r.returnTrend(6), "Returned")));
        grid.add(chartCard("Most borrowed titles",
                new ChartPanel(ChartPanel.Kind.HBAR).data(r.topBooks(7))));
        grid.add(chartCard("Busiest readers",
                new ChartPanel(ChartPanel.Kind.HBAR).data(r.topMembers(7))));
        grid.add(chartCard("Members by category",
                new ChartPanel(ChartPanel.Kind.DONUT).data(r.membersByType())));
        body.add(grid, BorderLayout.CENTER);

        JPanel footer = Ui.transparent(new GridLayout(1, 2, Theme.GAP, 0));
        footer.setPreferredSize(new Dimension(0, 210));
        footer.add(chartCard("Loan outcomes", new ChartPanel(ChartPanel.Kind.BAR).data(r.loanStatusBreakdown())));

        List<ReportService.Metric> demand = r.acquisitionSuggestions(5);
        Card suggestions = Ui.panel("Titles to consider buying",
                demand.isEmpty()
                        ? DashboardPage.emptyState("No unmet demand", "Nothing has a waiting list right now.")
                        : new ChartPanel(ChartPanel.Kind.HBAR).data(demand).suffix(" waiting"),
                exportButton());
        footer.add(suggestions);
        body.add(footer, BorderLayout.SOUTH);

        body.revalidate();
        body.repaint();
    }

    private Card chartCard(String heading, ChartPanel chart) {
        chart.setPreferredSize(new Dimension(300, 200));
        return Ui.panel(heading, chart, null);
    }

    private Component exportButton() {
        Btn export = Btn.ghost("Export loans", "download").compact();
        export.addActionListener(e -> {
            Path p = ctx.io().exportLoans(Path.of("exports", "loans.csv"));
            window.toast("Exported to " + p.toAbsolutePath(), Toast.Kind.SUCCESS);
        });
        return export;
    }
}
