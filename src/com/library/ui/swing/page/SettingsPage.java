package com.library.ui.swing.page;

import com.library.AppContext;
import com.library.exception.LibraryException;
import com.library.model.AuditEntry;
import com.library.model.MemberType;
import com.library.model.Permission;
import com.library.ui.swing.MainWindow;
import com.library.ui.swing.Page;
import com.library.ui.swing.Theme;
import com.library.ui.swing.component.*;
import com.library.util.Dates;
import com.library.util.Money;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.nio.file.Path;

/** Account settings, circulation policy reference, data tools and the audit trail. */
public class SettingsPage extends Page {

    private final DefaultTableModel auditModel = new DefaultTableModel(
            new String[] { "When", "Actor", "Action", "Entity", "Reference", "Detail" }, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable auditTable = Ui.table(auditModel);

    public SettingsPage(AppContext ctx, MainWindow window) {
        super(ctx, window);
        buildUi();
    }

    @Override public String title() { return "Settings"; }

    @Override public String subtitle() { return "Account, policies, data tools and the audit trail"; }

    private void buildUi() {
        JPanel top = Ui.transparent(new GridLayout(1, 3, Theme.GAP, 0));
        top.setPreferredSize(new Dimension(0, 250));
        top.add(buildAccountCard());
        top.add(buildPolicyCard());
        top.add(buildDataCard());
        add(top, BorderLayout.NORTH);

        Ui.setColumnWidths(auditTable, 150, 90, 120, 100, 110, 420);
        JScrollPane scroll = Ui.scroll(auditTable);
        add(Ui.panel("Audit trail", scroll, null), BorderLayout.CENTER);
    }

    private Card buildAccountCard() {
        JPanel p = Ui.transparent(null);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        var m = session().getMember();
        for (String[] pair : new String[][] {
                { "Signed in as", m.getFullName() },
                { "Email", m.getEmail() },
                { "Role", m.getRole().label() },
                { "Category", m.getType().label() },
                { "Last sign-in", Dates.format(m.getLastLogin()) } }) {
            JLabel l = Ui.label(pair[0] + ":  " + pair[1], Theme.small(), Theme.textMuted());
            l.setAlignmentX(Component.LEFT_ALIGNMENT);
            l.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
            p.add(l);
        }
        p.add(Ui.gap(0, 10));

        Btn changePassword = Btn.secondary("Change password", "shield");
        changePassword.setAlignmentX(Component.LEFT_ALIGNMENT);
        changePassword.addActionListener(e -> changePassword());
        p.add(changePassword);
        p.add(Box.createVerticalGlue());

        return Ui.panel("Your account", p, null);
    }

    private Card buildPolicyCard() {
        JPanel p = Ui.transparent(null);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel header = Ui.label(String.format("%-9s %5s %6s %9s %6s", "CATEGORY", "BOOKS", "DAYS", "FINE/DAY", "RENEW"),
                Theme.mono(), Theme.textFaint());
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(header);
        for (MemberType t : MemberType.values()) {
            JLabel l = Ui.label(String.format("%-9s %5d %6d %9s %6d",
                    t.label(), t.maxBooks(), t.loanDays(), Money.plain(t.finePerDay()), t.maxRenewals()),
                    Theme.mono(), Theme.text());
            l.setAlignmentX(Component.LEFT_ALIGNMENT);
            l.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
            p.add(l);
        }
        p.add(Ui.gap(0, 10));
        for (String note : new String[] {
                "Borrowing is blocked above " + Money.format(com.library.service.CirculationService.FINE_BORROWING_LIMIT) + " in fines.",
                "Reservations must be collected within "
                        + com.library.service.CirculationService.RESERVATION_PICKUP_DAYS + " days.",
                "Fines are capped at the replacement price of the book." }) {
            JLabel l = Ui.label("\u2022 " + note, Theme.tiny(), Theme.textMuted());
            l.setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(l);
        }
        p.add(Box.createVerticalGlue());
        return Ui.panel("Circulation policy", p, null);
    }

    private Card buildDataCard() {
        JPanel p = Ui.transparent(null);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        Btn backup = Btn.secondary("Back up now", "download");
        backup.addActionListener(e -> {
            Path path = ctx.backups().backup(actorId());
            window.toast("Backup written to " + path.toAbsolutePath(), Toast.Kind.SUCCESS);
        });
        Btn importBooks = Btn.secondary("Import books from CSV", "upload");
        importBooks.addActionListener(e -> importBooks());
        Btn exportAll = Btn.secondary("Export everything", "download");
        exportAll.addActionListener(e -> {
            ctx.io().exportBooks(Path.of("exports", "catalogue.csv"));
            ctx.io().exportMembers(Path.of("exports", "members.csv"));
            ctx.io().exportLoans(Path.of("exports", "loans.csv"));
            window.toast("Three files written to the exports folder", Toast.Kind.SUCCESS);
        });
        Btn runChecks = Btn.secondary("Run alert sweep", "bell");
        runChecks.addActionListener(e -> {
            int n = ctx.notifier().runChecks();
            window.toast(n + " new alert(s) raised", Toast.Kind.INFO);
        });

        for (Btn b : new Btn[] { backup, importBooks, exportAll, runChecks }) {
            b.setAlignmentX(Component.LEFT_ALIGNMENT);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            p.add(b);
            p.add(Ui.gap(0, 8));
        }
        boolean allowed = session().can(Permission.MANAGE_SETTINGS);
        backup.setEnabled(allowed);
        importBooks.setEnabled(allowed);

        JLabel note = Ui.label("Data folder: " + ctx.store().directory().toAbsolutePath(),
                Theme.tiny(), Theme.textFaint());
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(note);
        p.add(Box.createVerticalGlue());
        return Ui.panel("Data tools", p, null);
    }

    private void importBooks() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose a CSV file");
        if (chooser.showOpenDialog(window) != JFileChooser.APPROVE_OPTION) return;
        try {
            var report = ctx.io().importBooks(chooser.getSelectedFile().toPath(), actorId());
            window.toast(report.imported() + " imported, " + report.skipped() + " skipped", Toast.Kind.SUCCESS);
            refresh();
        } catch (LibraryException ex) {
            window.toast(ex.getMessage(), Toast.Kind.ERROR);
        }
    }

    private void changePassword() {
        JPasswordField oldPw = new JPasswordField();
        JPasswordField newPw = new JPasswordField();
        Object[] fields = { "Current password", oldPw, "New password (min 6 characters)", newPw };
        if (JOptionPane.showConfirmDialog(window, fields, "Change password",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            ctx.auth().changePassword(session().getMember(),
                    new String(oldPw.getPassword()), new String(newPw.getPassword()));
            window.toast("Password updated", Toast.Kind.SUCCESS);
        } catch (LibraryException ex) {
            window.toast(ex.getMessage(), Toast.Kind.ERROR);
        }
    }

    @Override public void refresh() {
        auditModel.setRowCount(0);
        if (!session().can(Permission.VIEW_AUDIT)) {
            auditModel.addRow(new Object[] { "-", "-", "-", "-", "-", "Only administrators may view the audit trail." });
            return;
        }
        for (AuditEntry a : ctx.audit().latest(200)) {
            auditModel.addRow(new Object[] {
                    Dates.format(a.getAt()), a.getActorId(), a.getAction(),
                    a.getEntity(), a.getEntityId(), a.getDetail()
            });
        }
    }
}
