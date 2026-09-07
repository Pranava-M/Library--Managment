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
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

/** The issue desk: a quick issue form on the left and the live loan register on the right. */
public class CirculationPage extends Page {

    private final InputField memberField = new InputField("Member id or email", 18).icon("users");
    private final InputField isbnField = new InputField("ISBN or title", 18).icon("book");
    private final JLabel memberSummary = Ui.muted(" ");
    private final JLabel bookSummary = Ui.muted(" ");
    private final JLabel eligibility = Ui.label(" ", Theme.small(), Theme.textMuted());

    private final JComboBox<String> filterBox = Ui.combo("Open loans", "Overdue only", "Due this week", "All loans");
    private final InputField loanSearch = new InputField("Filter by loan, title or member", 24).icon("search");
    private final DefaultTableModel model = new DefaultTableModel(
            new String[] { "Loan", "Title", "Member", "Issued", "Due", "Renewals", "Fine", "Status" }, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = Ui.table(model);
    private final List<Loan> visible = new ArrayList<>();
    private final JLabel countLabel = Ui.muted("");

    private Member resolvedMember;
    private Book resolvedBook;

    public CirculationPage(AppContext ctx, MainWindow window) {
        super(ctx, window);
        buildUi();
    }

    @Override public String title() { return "Circulation"; }

    @Override public String subtitle() { return "Issue, return and renew books"; }

    private void buildUi() {
        JPanel split = Ui.transparent(new BorderLayout(Theme.GAP, 0));
        split.add(buildIssuePanel(), BorderLayout.WEST);
        split.add(buildRegisterPanel(), BorderLayout.CENTER);
        add(split, BorderLayout.CENTER);
    }

    private Card buildIssuePanel() {
        Card card = new Card(new BorderLayout(0, 12));
        card.setPreferredSize(new Dimension(340, 0));

        JPanel formPanel = Ui.transparent(null);
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));

        memberField.addKeyListener(new KeyAdapter() {
            @Override public void keyReleased(KeyEvent e) { resolveMember(); }
        });
        isbnField.addKeyListener(new KeyAdapter() {
            @Override public void keyReleased(KeyEvent e) { resolveBook(); }
        });

        JPanel memberBlock = Ui.field("MEMBER", memberField);
        JPanel bookBlock = Ui.field("BOOK", isbnField);
        for (JComponent c : new JComponent[] { memberBlock, bookBlock }) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        }
        memberSummary.setAlignmentX(Component.LEFT_ALIGNMENT);
        bookSummary.setAlignmentX(Component.LEFT_ALIGNMENT);
        eligibility.setAlignmentX(Component.LEFT_ALIGNMENT);

        Btn issue = Btn.primary("Issue book", "swap");
        issue.setAlignmentX(Component.LEFT_ALIGNMENT);
        issue.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        issue.addActionListener(e -> issue());

        Btn reserve = Btn.secondary("Place reservation", "bookmark");
        reserve.setAlignmentX(Component.LEFT_ALIGNMENT);
        reserve.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        reserve.addActionListener(e -> reserve());

        formPanel.add(Ui.heading("Quick issue"));
        formPanel.add(Ui.gap(0, 12));
        formPanel.add(memberBlock);
        formPanel.add(Ui.gap(0, 4));
        formPanel.add(memberSummary);
        formPanel.add(Ui.gap(0, 12));
        formPanel.add(bookBlock);
        formPanel.add(Ui.gap(0, 4));
        formPanel.add(bookSummary);
        formPanel.add(Ui.gap(0, 12));
        formPanel.add(eligibility);
        formPanel.add(Ui.gap(0, 14));
        formPanel.add(issue);
        formPanel.add(Ui.gap(0, 8));
        formPanel.add(reserve);
        formPanel.add(Box.createVerticalGlue());

        JPanel rules = Ui.transparent(new GridLayout(0, 1, 0, 3));
        rules.add(Ui.label("BORROWING RULES", Theme.font(10, Font.BOLD), Theme.textFaint()));
        for (MemberType t : MemberType.values()) {
            rules.add(Ui.label(String.format("%-8s %d books \u00b7 %d days \u00b7 %s/day",
                    t.label(), t.maxBooks(), t.loanDays(), Money.format(t.finePerDay())),
                    Theme.tiny(), Theme.textMuted()));
        }

        card.add(formPanel, BorderLayout.CENTER);
        card.add(rules, BorderLayout.SOUTH);
        return card;
    }

    private Card buildRegisterPanel() {
        Card card = new Card(new BorderLayout(0, Theme.GAP));

        filterBox.addActionListener(e -> reload());
        loanSearch.addKeyListener(new KeyAdapter() {
            @Override public void keyReleased(KeyEvent e) { reload(); }
        });

        Btn ret = Btn.success("Return", "check");
        ret.addActionListener(e -> returnLoan(LoanStatus.RETURNED));
        Btn renew = Btn.secondary("Renew", "refresh");
        renew.addActionListener(e -> renew());
        Btn lost = Btn.danger("Mark lost", "alert");
        lost.addActionListener(e -> returnLoan(LoanStatus.LOST));
        Btn damaged = Btn.secondary("Mark damaged", "alert");
        damaged.addActionListener(e -> returnLoan(LoanStatus.DAMAGED));

        JPanel top = Ui.transparent(new BorderLayout(Theme.GAP, 10));
        top.add(Ui.row(10, loanSearch, filterBox), BorderLayout.WEST);
        top.add(Ui.rowRight(8, ret, renew, damaged, lost), BorderLayout.EAST);

        Ui.setColumnWidths(table, 90, 250, 170, 110, 110, 80, 90, 100);
        table.getColumnModel().getColumn(6).setCellRenderer(Ui.rightRenderer());
        table.getColumnModel().getColumn(7).setCellRenderer(Ui.pillRenderer(v -> switch (String.valueOf(v)) {
            case "Active" -> Theme.SUCCESS;
            case "Overdue" -> Theme.DANGER;
            case "Returned" -> Theme.textMuted();
            case "Lost" -> Theme.DANGER;
            case "Damaged" -> Theme.WARNING;
            default -> Theme.PRIMARY;
        }));

        card.add(top, BorderLayout.NORTH);
        card.add(Ui.scroll(table), BorderLayout.CENTER);
        card.add(countLabel, BorderLayout.SOUTH);
        return card;
    }

    @Override public void refresh() {
        ctx.circulation().refreshOverdueState();
        reload();
        resolveMember();
        resolveBook();
    }

    private void reload() {
        String q = loanSearch.getText().toLowerCase().trim();
        int filter = filterBox.getSelectedIndex();
        List<Loan> source = switch (filter) {
            case 1 -> ctx.circulation().overdueLoans();
            case 2 -> ctx.loans().findDueBetween(Dates.today(), Dates.today().plusDays(7));
            case 3 -> ctx.loans().findAll();
            default -> ctx.circulation().openLoans();
        };

        model.setRowCount(0);
        visible.clear();
        for (Loan l : source) {
            String title = ctx.books().findById(l.getIsbn()).map(Book::getTitle).orElse(l.getIsbn());
            String member = ctx.members().findById(l.getMemberId()).map(Member::getFullName).orElse(l.getMemberId());
            if (!q.isEmpty() && !(l.getId() + " " + title + " " + member).toLowerCase().contains(q)) continue;
            visible.add(l);
            model.addRow(new Object[] {
                    l.getId(), title, member,
                    Dates.format(l.getIssueDate()), Dates.format(l.getDueDate()),
                    l.getRenewals(), Money.format(l.getFine()), l.getStatus().label()
            });
        }
        countLabel.setText(visible.size() + " loan(s) listed");
    }

    // ---------------------------------------------------------------- issuing

    private void resolveMember() {
        String q = memberField.getText().trim();
        resolvedMember = null;
        if (q.isEmpty()) {
            memberSummary.setText(" ");
            updateEligibility();
            return;
        }
        resolvedMember = ctx.members().findById(q.toUpperCase())
                .or(() -> ctx.members().findByEmail(q))
                .or(() -> ctx.members().findFirst(m -> m.getFullName().equalsIgnoreCase(q)))
                .orElse(null);
        if (resolvedMember == null) {
            memberSummary.setText("No member matches \"" + q + "\"");
            memberSummary.setForeground(Theme.DANGER);
        } else {
            memberSummary.setText(resolvedMember.getFullName() + " \u00b7 " + resolvedMember.getType().label()
                    + " \u00b7 holding " + ctx.memberService().borrowingSummary(resolvedMember)
                    + " \u00b7 fine " + Money.format(resolvedMember.getOutstandingFine()));
            memberSummary.setForeground(Theme.textMuted());
        }
        updateEligibility();
    }

    private void resolveBook() {
        String q = isbnField.getText().trim();
        resolvedBook = null;
        if (q.isEmpty()) {
            bookSummary.setText(" ");
            updateEligibility();
            return;
        }
        resolvedBook = ctx.books().findById(q.replaceAll("[\\s-]", ""))
                .or(() -> ctx.books().findFirst(b -> b.getTitle().equalsIgnoreCase(q)))
                .or(() -> ctx.books().findFirst(b -> b.getTitle().toLowerCase().contains(q.toLowerCase())))
                .orElse(null);
        if (resolvedBook == null) {
            bookSummary.setText("No title matches \"" + q + "\"");
            bookSummary.setForeground(Theme.DANGER);
        } else {
            bookSummary.setText(resolvedBook.getTitle() + " \u00b7 "
                    + resolvedBook.getAvailableCopies() + " of " + resolvedBook.getTotalCopies() + " on shelf");
            bookSummary.setForeground(Theme.textMuted());
        }
        updateEligibility();
    }

    /** Runs the borrowing rules as the operator types, before they press anything. */
    private void updateEligibility() {
        if (resolvedMember == null || resolvedBook == null) {
            eligibility.setText(" ");
            return;
        }
        try {
            ctx.circulation().assertCanBorrow(resolvedMember, resolvedBook);
            eligibility.setText("Ready to issue \u00b7 due "
                    + Dates.format(Dates.today().plusDays(resolvedMember.getType().loanDays())));
            eligibility.setForeground(Theme.SUCCESS);
        } catch (LibraryException ex) {
            eligibility.setText("<html><div style='width:290px'>" + ex.getMessage() + "</div></html>");
            eligibility.setForeground(Theme.DANGER);
        }
    }

    private void issue() {
        if (resolvedMember == null || resolvedBook == null) {
            window.toast("Enter both a member and a book", Toast.Kind.INFO);
            return;
        }
        try {
            Loan loan = ctx.circulation().issue(resolvedMember.getId(), resolvedBook.getIsbn(), actorId());
            window.toast("Issued \u00b7 " + loan.getId() + " due " + Dates.format(loan.getDueDate()), Toast.Kind.SUCCESS);
            memberField.setText("");
            isbnField.setText("");
            resolvedMember = null;
            resolvedBook = null;
            memberSummary.setText(" ");
            bookSummary.setText(" ");
            eligibility.setText(" ");
            reload();
        } catch (LibraryException ex) {
            window.toast(ex.getMessage(), Toast.Kind.ERROR);
        }
    }

    private void reserve() {
        if (resolvedMember == null || resolvedBook == null) {
            window.toast("Enter both a member and a book", Toast.Kind.INFO);
            return;
        }
        try {
            ctx.circulation().reserve(resolvedMember.getId(), resolvedBook.getIsbn(), actorId());
            window.toast("Reservation placed", Toast.Kind.SUCCESS);
        } catch (LibraryException ex) {
            window.toast(ex.getMessage(), Toast.Kind.ERROR);
        }
    }

    // ---------------------------------------------------------------- returns

    private Loan selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            window.toast("Select a loan first", Toast.Kind.INFO);
            return null;
        }
        return visible.get(table.convertRowIndexToModel(row));
    }

    private void returnLoan(LoanStatus condition) {
        Loan loan = selected();
        if (loan == null) return;
        String verb = switch (condition) {
            case LOST -> "Mark as lost";
            case DAMAGED -> "Mark as damaged";
            default -> "Return";
        };
        int choice = JOptionPane.showConfirmDialog(window, verb + " loan " + loan.getId() + "?",
                "Confirm", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) return;
        try {
            Loan closed = ctx.circulation().returnBook(loan.getId(), actorId(), condition);
            refresh();
            window.toast(closed.getFine() > 0
                    ? "Closed with a fine of " + Money.format(closed.getFine())
                    : "Returned with no fine", Toast.Kind.SUCCESS);
        } catch (LibraryException ex) {
            window.toast(ex.getMessage(), Toast.Kind.ERROR);
        }
    }

    private void renew() {
        Loan loan = selected();
        if (loan == null) return;
        try {
            Loan renewed = ctx.circulation().renew(loan.getId(), actorId());
            refresh();
            window.toast("Renewed until " + Dates.format(renewed.getDueDate()), Toast.Kind.SUCCESS);
        } catch (LibraryException ex) {
            window.toast(ex.getMessage(), Toast.Kind.ERROR);
        }
    }
}
