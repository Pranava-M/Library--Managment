package com.library.ui.swing.page;

import com.library.AppContext;
import com.library.exception.LibraryException;
import com.library.model.*;
import com.library.ui.swing.MainWindow;
import com.library.ui.swing.Page;
import com.library.ui.swing.Theme;
import com.library.ui.swing.component.*;
import com.library.util.Dates;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** The hold queue: who is waiting for what, and which holds are ready for pickup. */
public class ReservationsPage extends Page {

    private final JComboBox<String> filterBox = Ui.combo("Pending", "Ready for pickup", "All reservations");
    private final DefaultTableModel model = new DefaultTableModel(
            new String[] { "Ref", "Title", "Member", "Placed", "Position", "Ready on", "Expires", "Status" }, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = Ui.table(model);
    private final List<Reservation> visible = new ArrayList<>();
    private final JPanel statsRow = Ui.transparent(new GridLayout(1, 3, Theme.GAP, 0));

    public ReservationsPage(AppContext ctx, MainWindow window) {
        super(ctx, window);
        buildUi();
    }

    @Override public String title() { return "Reservations"; }

    @Override public String subtitle() { return "Waiting lists for titles that are fully issued"; }

    private void buildUi() {
        statsRow.setPreferredSize(new Dimension(0, 118));
        add(statsRow, BorderLayout.NORTH);

        Card card = new Card(new BorderLayout(0, Theme.GAP));
        filterBox.addActionListener(e -> reload());

        Btn issue = Btn.primary("Issue to member", "swap");
        issue.addActionListener(e -> issueToHolder());
        Btn cancel = Btn.danger("Cancel hold", "close");
        cancel.addActionListener(e -> cancel());
        Btn sweep = Btn.secondary("Expire stale holds", "clock");
        sweep.addActionListener(e -> {
            int n = ctx.circulation().expireStaleReservations(actorId());
            refresh();
            window.toast(n == 0 ? "No holds had expired" : n + " hold(s) expired", Toast.Kind.INFO);
        });

        JPanel top = Ui.transparent(new BorderLayout(Theme.GAP, 10));
        top.add(Ui.row(10, filterBox), BorderLayout.WEST);
        top.add(Ui.rowRight(8, issue, sweep, cancel), BorderLayout.EAST);

        Ui.setColumnWidths(table, 80, 250, 180, 120, 80, 110, 110, 130);
        table.getColumnModel().getColumn(7).setCellRenderer(Ui.pillRenderer(v -> switch (String.valueOf(v)) {
            case "Ready for pickup" -> Theme.SUCCESS;
            case "Waiting" -> Theme.WARNING;
            case "Fulfilled" -> Theme.PRIMARY;
            default -> Theme.textMuted();
        }));

        card.add(top, BorderLayout.NORTH);
        card.add(Ui.scroll(table), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
    }

    @Override public void refresh() {
        statsRow.removeAll();
        List<Reservation> pending = ctx.reservations().findPending();
        long ready = pending.stream().filter(r -> r.getStatus() == ReservationStatus.READY).count();
        long titles = pending.stream().map(Reservation::getIsbn).distinct().count();

        statsRow.add(new StatCard("Pending holds", "bookmark", Theme.PRIMARY)
                .value(String.valueOf(pending.size())).note(titles + " title(s) affected"));
        statsRow.add(new StatCard("Ready for pickup", "check", Theme.SUCCESS)
                .value(String.valueOf(ready)).note("Collect within "
                        + com.library.service.CirculationService.RESERVATION_PICKUP_DAYS + " days"));
        statsRow.add(new StatCard("Longest queue", "users", Theme.WARNING)
                .value(String.valueOf(longestQueue(pending)))
                .note("Consider buying more copies"));
        statsRow.revalidate();
        reload();
    }

    private int longestQueue(List<Reservation> pending) {
        return pending.stream()
                .collect(java.util.stream.Collectors.groupingBy(Reservation::getIsbn,
                        java.util.stream.Collectors.counting()))
                .values().stream().mapToInt(Long::intValue).max().orElse(0);
    }

    private void reload() {
        int filter = filterBox.getSelectedIndex();
        model.setRowCount(0);
        visible.clear();
        List<Reservation> source = filter == 2 ? ctx.reservations().findAll() : ctx.reservations().findPending();

        for (Reservation r : source) {
            if (filter == 1 && r.getStatus() != ReservationStatus.READY) continue;
            visible.add(r);
            model.addRow(new Object[] {
                    r.getId(),
                    ctx.books().findById(r.getIsbn()).map(Book::getTitle).orElse(r.getIsbn()),
                    ctx.members().findById(r.getMemberId()).map(Member::getFullName).orElse(r.getMemberId()),
                    Dates.format(r.getPlacedAt()),
                    r.getQueuePosition(),
                    Dates.format(r.getReadyOn()),
                    Dates.format(r.getExpiresOn()),
                    r.getStatus().label()
            });
        }
    }

    private Reservation selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            window.toast("Select a reservation first", Toast.Kind.INFO);
            return null;
        }
        return visible.get(table.convertRowIndexToModel(row));
    }

    private void issueToHolder() {
        Reservation r = selected();
        if (r == null) return;
        try {
            Loan loan = ctx.circulation().issue(r.getMemberId(), r.getIsbn(), actorId());
            refresh();
            window.toast("Issued as " + loan.getId() + ", due " + Dates.format(loan.getDueDate()), Toast.Kind.SUCCESS);
        } catch (LibraryException ex) {
            window.toast(ex.getMessage(), Toast.Kind.ERROR);
        }
    }

    private void cancel() {
        Reservation r = selected();
        if (r == null) return;
        ctx.circulation().cancelReservation(r.getId(), actorId());
        refresh();
        window.toast("Reservation cancelled", Toast.Kind.SUCCESS);
    }
}
