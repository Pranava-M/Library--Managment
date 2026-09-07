package com.library.ui.swing.page;

import com.library.AppContext;
import com.library.exception.LibraryException;
import com.library.model.Member;
import com.library.model.Permission;
import com.library.ui.swing.MainWindow;
import com.library.ui.swing.Page;
import com.library.ui.swing.Theme;
import com.library.ui.swing.component.*;
import com.library.ui.swing.dialog.MemberDialog;
import com.library.util.Dates;
import com.library.util.Money;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

/** Member directory with filters and account maintenance actions. */
public class MembersPage extends Page {

    private final InputField search = new InputField("Name, email, phone or member id", 26).icon("search");
    private final JComboBox<String> filterBox = Ui.combo("All members", "Active only", "With fines",
            "Membership expired", "Locked accounts");
    private final DefaultTableModel model = new DefaultTableModel(
            new String[] { "ID", "Name", "Email", "Category", "Role", "Books", "Fine", "Expires", "Status" }, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = Ui.table(model);
    private final List<Member> visible = new ArrayList<>();
    private final JLabel countLabel = Ui.muted("");

    public MembersPage(AppContext ctx, MainWindow window) {
        super(ctx, window);
        buildUi();
    }

    @Override public String title() { return "Members"; }

    @Override public String subtitle() { return "Borrowing accounts and their privileges"; }

    private void buildUi() {
        Card card = new Card(new BorderLayout(0, Theme.GAP));

        search.addKeyListener(new KeyAdapter() {
            @Override public void keyReleased(KeyEvent e) { reload(); }
        });
        filterBox.addActionListener(e -> reload());

        JPanel actions = Ui.rowRight(8);
        if (session().can(Permission.MANAGE_MEMBERS)) {
            Btn add = Btn.primary("Register member", "plus");
            add.addActionListener(e -> openEditor(null));
            Btn edit = Btn.secondary("Edit", "edit");
            edit.addActionListener(e -> { Member m = selected(); if (m != null) openEditor(m); });
            Btn renew = Btn.secondary("Renew 12 months", "refresh");
            renew.addActionListener(e -> renewMembership());
            Btn unlock = Btn.secondary("Unlock", "shield");
            unlock.addActionListener(e -> unlock());
            Btn toggle = Btn.danger("Deactivate", "close");
            toggle.addActionListener(e -> toggleActive());
            actions.add(add);
            actions.add(edit);
            actions.add(renew);
            actions.add(unlock);
            actions.add(toggle);
        }
        if (session().can(Permission.EXPORT_DATA)) {
            Btn export = Btn.ghost("Export", "download");
            export.addActionListener(e -> {
                java.nio.file.Path p = ctx.io().exportMembers(java.nio.file.Path.of("exports", "members.csv"));
                window.toast("Exported to " + p.toAbsolutePath(), Toast.Kind.SUCCESS);
            });
            actions.add(export);
        }

        JPanel top = Ui.transparent(new BorderLayout(Theme.GAP, 10));
        top.add(Ui.row(10, search, filterBox), BorderLayout.WEST);
        top.add(actions, BorderLayout.EAST);

        Ui.setColumnWidths(table, 80, 190, 230, 90, 100, 70, 90, 110, 110);
        table.getColumnModel().getColumn(6).setCellRenderer(Ui.rightRenderer());
        table.getColumnModel().getColumn(8).setCellRenderer(Ui.pillRenderer(v -> switch (String.valueOf(v)) {
            case "Active" -> Theme.SUCCESS;
            case "Locked" -> Theme.DANGER;
            case "Expired" -> Theme.WARNING;
            default -> Theme.textMuted();
        }));

        card.add(top, BorderLayout.NORTH);
        card.add(Ui.scroll(table), BorderLayout.CENTER);
        card.add(countLabel, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
    }

    @Override public void refresh() { reload(); }

    private void reload() {
        String q = search.getText().toLowerCase().trim();
        int filter = filterBox.getSelectedIndex();
        model.setRowCount(0);
        visible.clear();

        for (Member m : ctx.memberService().allMembers()) {
            if (!q.isEmpty() && !matches(m, q)) continue;
            if (filter == 1 && !m.isActive()) continue;
            if (filter == 2 && m.getOutstandingFine() <= 0) continue;
            if (filter == 3 && !m.isMembershipExpired()) continue;
            if (filter == 4 && !m.isLocked()) continue;

            visible.add(m);
            model.addRow(new Object[] {
                    m.getId(), m.getFullName(), m.getEmail(), m.getType().label(), m.getRole().label(),
                    ctx.memberService().borrowingSummary(m), Money.format(m.getOutstandingFine()),
                    Dates.format(m.getMembershipExpiry()), statusOf(m)
            });
        }
        countLabel.setText(visible.size() + " member(s) listed");
    }

    private boolean matches(Member m, String q) {
        return (m.getFullName() + " " + m.getEmail() + " " + m.getPhone() + " " + m.getId()).toLowerCase().contains(q);
    }

    private String statusOf(Member m) {
        if (m.isLocked()) return "Locked";
        if (!m.isActive()) return "Inactive";
        if (m.isMembershipExpired()) return "Expired";
        return "Active";
    }

    private Member selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            window.toast("Select a member first", Toast.Kind.INFO);
            return null;
        }
        return visible.get(table.convertRowIndexToModel(row));
    }

    private void openEditor(Member m) {
        MemberDialog dialog = new MemberDialog(window, ctx, m);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refresh();
            window.toast(m == null ? "Member registered" : "Member updated", Toast.Kind.SUCCESS);
        }
    }

    private void renewMembership() {
        Member m = selected();
        if (m == null) return;
        ctx.memberService().renewMembership(m.getId(), 12, actorId());
        refresh();
        window.toast("Membership extended to " + Dates.format(m.getMembershipExpiry()), Toast.Kind.SUCCESS);
    }

    private void unlock() {
        Member m = selected();
        if (m == null) return;
        ctx.auth().unlock(m, actorId());
        refresh();
        window.toast(m.getFullName() + " can sign in again", Toast.Kind.SUCCESS);
    }

    private void toggleActive() {
        Member m = selected();
        if (m == null) return;
        try {
            if (m.isActive()) {
                ctx.memberService().deactivate(m.getId(), actorId());
                window.toast("Account deactivated", Toast.Kind.SUCCESS);
            } else {
                ctx.memberService().activate(m.getId(), actorId());
                window.toast("Account reactivated", Toast.Kind.SUCCESS);
            }
            refresh();
        } catch (LibraryException ex) {
            window.toast(ex.getMessage(), Toast.Kind.ERROR);
        }
    }
}
