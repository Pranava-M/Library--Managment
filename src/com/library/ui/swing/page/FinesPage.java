package com.library.ui.swing.page;

import com.library.AppContext;
import com.library.exception.LibraryException;
import com.library.model.*;
import com.library.ui.swing.MainWindow;
import com.library.ui.swing.Page;
import com.library.ui.swing.Theme;
import com.library.ui.swing.component.*;
import com.library.util.Dates;
import com.library.util.Money;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Outstanding balances, collection of payments, waivers and the receipt history. */
public class FinesPage extends Page {

    private final DefaultTableModel duesModel = new DefaultTableModel(
            new String[] { "Member", "Category", "Open loans", "Overdue", "Outstanding" }, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final DefaultTableModel receiptsModel = new DefaultTableModel(
            new String[] { "Receipt", "Member", "Loan", "Amount", "Method", "Collected on" }, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable duesTable = Ui.table(duesModel);
    private final JTable receiptsTable = Ui.table(receiptsModel);
    private final List<Member> debtors = new ArrayList<>();
    private final JPanel statsRow = Ui.transparent(new GridLayout(1, 4, Theme.GAP, 0));

    public FinesPage(AppContext ctx, MainWindow window) {
        super(ctx, window);
        buildUi();
    }

    @Override public String title() { return "Fines"; }

    @Override public String subtitle() { return "Balances, collections and waivers"; }

    private void buildUi() {
        statsRow.setPreferredSize(new Dimension(0, 118));
        add(statsRow, BorderLayout.NORTH);

        Btn collect = Btn.primary("Collect payment", "rupee");
        collect.addActionListener(e -> collect(false));
        Btn waive = Btn.secondary("Waive", "check");
        waive.addActionListener(e -> collect(true));
        waive.setEnabled(session().can(Permission.WAIVE_FINE));

        Ui.setColumnWidths(duesTable, 220, 100, 90, 90, 120);
        duesTable.getColumnModel().getColumn(4).setCellRenderer(Ui.rightRenderer());
        Ui.setColumnWidths(receiptsTable, 90, 200, 100, 110, 100, 150);
        receiptsTable.getColumnModel().getColumn(3).setCellRenderer(Ui.rightRenderer());

        JScrollPane duesScroll = Ui.scroll(duesTable);
        duesScroll.setPreferredSize(new Dimension(0, 250));
        JScrollPane receiptScroll = Ui.scroll(receiptsTable);
        receiptScroll.setPreferredSize(new Dimension(0, 220));

        Card dues = Ui.panel("Members with an outstanding balance", duesScroll, Ui.rowRight(8, collect, waive));
        Card receipts = Ui.panel("Recent receipts", receiptScroll, null);

        JPanel stack = Ui.transparent(new GridLayout(2, 1, 0, Theme.GAP));
        stack.add(dues);
        stack.add(receipts);
        add(stack, BorderLayout.CENTER);
    }

    @Override public void refresh() {
        ctx.circulation().refreshOverdueState();

        statsRow.removeAll();
        double outstanding = ctx.members().stream().mapToDouble(Member::getOutstandingFine).sum();
        statsRow.add(new StatCard("Outstanding", "rupee", Theme.DANGER)
                .value(Money.format(outstanding))
                .note(ctx.members().findWithFines().size() + " member(s) owe money"));
        statsRow.add(new StatCard("Collected this month", "check", Theme.SUCCESS)
                .value(Money.format(ctx.payments().collectedSince(Dates.today().withDayOfMonth(1))))
                .note("Across " + ctx.payments().count() + " receipts overall"));
        statsRow.add(new StatCard("Collected all time", "chart", Theme.PRIMARY)
                .value(Money.format(ctx.payments().totalCollected()))
                .note("Excludes waived amounts"));
        statsRow.add(new StatCard("Waived", "shield", Theme.WARNING)
                .value(Money.format(ctx.payments().totalWaived()))
                .note("Granted by staff"));
        statsRow.revalidate();

        duesModel.setRowCount(0);
        debtors.clear();
        for (Member m : ctx.members().findWithFines()) {
            debtors.add(m);
            long overdue = ctx.loans().findOpenByMember(m.getId()).stream().filter(Loan::isOverdue).count();
            duesModel.addRow(new Object[] {
                    m.getFullName(), m.getType().label(),
                    ctx.loans().findOpenByMember(m.getId()).size(), overdue,
                    Money.format(m.getOutstandingFine())
            });
        }

        receiptsModel.setRowCount(0);
        for (Payment p : ctx.payments().recent(25)) {
            receiptsModel.addRow(new Object[] {
                    p.getId(),
                    ctx.members().findById(p.getMemberId()).map(Member::getFullName).orElse(p.getMemberId()),
                    p.getLoanId() == null || p.getLoanId().isBlank() ? "-" : p.getLoanId(),
                    Money.format(p.getAmount()),
                    p.isWaiver() ? "Waiver" : p.getMethod(),
                    Dates.format(p.getPaidAt())
            });
        }
    }

    private void collect(boolean waiver) {
        int row = duesTable.getSelectedRow();
        if (row < 0) {
            window.toast("Select a member first", Toast.Kind.INFO);
            return;
        }
        Member member = debtors.get(duesTable.convertRowIndexToModel(row));

        String prompt = (waiver ? "Amount to waive for " : "Amount received from ") + member.getFullName()
                + "\nOutstanding: " + Money.format(member.getOutstandingFine());
        String input = JOptionPane.showInputDialog(window, prompt,
                Money.plain(member.getOutstandingFine()));
        if (input == null) return;

        try {
            double amount = Double.parseDouble(input.trim());
            if (waiver) {
                String reason = JOptionPane.showInputDialog(window, "Reason for the waiver", "Goodwill");
                ctx.circulation().waiveFine(member.getId(), amount, reason, actorId());
                window.toast(Money.format(amount) + " waived", Toast.Kind.SUCCESS);
            } else {
                String[] methods = { "CASH", "CARD", "UPI", "ONLINE" };
                String method = (String) JOptionPane.showInputDialog(window, "Payment method", "Method",
                        JOptionPane.QUESTION_MESSAGE, null, methods, methods[0]);
                ctx.circulation().payFine(member.getId(), null, amount, method, actorId());
                window.toast("Receipt issued for " + Money.format(amount), Toast.Kind.SUCCESS);
            }
            refresh();
        } catch (NumberFormatException ex) {
            window.toast("Enter a valid amount", Toast.Kind.ERROR);
        } catch (LibraryException ex) {
            window.toast(ex.getMessage(), Toast.Kind.ERROR);
        }
    }
}
