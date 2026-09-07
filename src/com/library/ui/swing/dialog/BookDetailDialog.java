package com.library.ui.swing.dialog;

import com.library.AppContext;
import com.library.model.Book;
import com.library.model.Loan;
import com.library.model.Member;
import com.library.model.Reservation;
import com.library.ui.swing.Theme;
import com.library.ui.swing.component.*;
import com.library.util.Dates;
import com.library.util.Money;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/** Read-only view of a title: metadata, availability, waiting list and suggestions. */
public class BookDetailDialog extends BaseDialog {

    public BookDetailDialog(Window owner, AppContext ctx, Book book) {
        super(owner, book.getTitle(), ctx.catalog().authorNames(book) + "  \u00b7  " + book.getIsbn(), 620, 600);

        JPanel stats = Ui.transparent(new GridLayout(1, 3, 10, 0));
        stats.add(miniStat("On shelf", book.getAvailableCopies() + " / " + book.getTotalCopies(),
                book.getAvailableCopies() > 0 ? Theme.SUCCESS : Theme.DANGER));
        stats.add(miniStat("Times borrowed", String.valueOf(ctx.loans().findByBook(book.getIsbn()).size()), Theme.PRIMARY));
        stats.add(miniStat("Replacement value", Money.format(book.getPrice()), Theme.WARNING));
        addWide(stats);

        addWide(detailGrid(ctx, book));

        List<Reservation> queue = ctx.reservations().queueFor(book.getIsbn());
        if (!queue.isEmpty()) {
            JPanel list = Ui.transparent(null);
            list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
            for (Reservation r : queue) {
                String name = ctx.members().findById(r.getMemberId()).map(Member::getFullName).orElse(r.getMemberId());
                JLabel l = Ui.body("  " + r.getQueuePosition() + ".  " + name + "   \u00b7   " + r.getStatus().label());
                l.setAlignmentX(Component.LEFT_ALIGNMENT);
                l.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
                list.add(l);
            }
            addWide(Ui.field("WAITING LIST (" + queue.size() + ")", list));
        }

        List<Loan> open = ctx.loans().findByBook(book.getIsbn()).stream().filter(Loan::isOpen).toList();
        if (!open.isEmpty()) {
            JPanel list = Ui.transparent(null);
            list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
            for (Loan l : open) {
                String name = ctx.members().findById(l.getMemberId()).map(Member::getFullName).orElse(l.getMemberId());
                JLabel label = Ui.body("  " + name + "   \u00b7   due " + Dates.format(l.getDueDate())
                        + (l.isOverdue() ? "   \u00b7   overdue by " + l.getDaysOverdue() + " days" : ""));
                label.setForeground(l.isOverdue() ? Theme.DANGER : Theme.text());
                label.setAlignmentX(Component.LEFT_ALIGNMENT);
                label.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
                list.add(label);
            }
            addWide(Ui.field("CURRENTLY WITH", list));
        }

        List<Book> also = ctx.catalog().recommendations(book.getIsbn(), 4);
        if (!also.isEmpty()) {
            JPanel list = Ui.transparent(null);
            list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
            for (Book b : also) {
                JLabel l = Ui.body("  \u2022  " + b.getTitle() + "   \u00b7   " + ctx.catalog().authorNames(b));
                l.setAlignmentX(Component.LEFT_ALIGNMENT);
                l.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
                list.add(l);
            }
            addWide(Ui.field("READERS ALSO BORROWED", list));
        }

        if (book.getDescription() != null && !book.getDescription().isBlank()) {
            JTextArea area = new JTextArea(book.getDescription());
            area.setEditable(false);
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
            area.setOpaque(false);
            area.setFont(Theme.body());
            area.setForeground(Theme.textMuted());
            addWide(Ui.field("DESCRIPTION", area));
        }

        addFiller();
        addCancel("Close");
    }

    private JPanel detailGrid(AppContext ctx, Book book) {
        JPanel grid = Ui.transparent(new GridLayout(0, 2, 16, 8));
        grid.add(pair("Genre", ctx.catalog().genreName(book)));
        grid.add(pair("Language", book.getLanguage()));
        grid.add(pair("Publisher", book.getPublisher() == null ? "-" : book.getPublisher()));
        grid.add(pair("Published", book.getPublicationYear() == 0 ? "-" : String.valueOf(book.getPublicationYear())));
        grid.add(pair("Pages", book.getPageCount() == 0 ? "-" : String.valueOf(book.getPageCount())));
        grid.add(pair("Shelf", book.getShelfLocation() == null ? "-" : book.getShelfLocation()));
        grid.add(pair("Added on", Dates.format(book.getAddedOn())));
        grid.add(pair("Borrowable", book.isReferenceOnly() ? "Reference only" : "Yes"));
        return grid;
    }

    private JPanel pair(String caption, String value) {
        JPanel p = Ui.transparent(null);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel c = Ui.label(caption.toUpperCase(), Theme.font(10, Font.BOLD), Theme.textFaint());
        JLabel v = Ui.label(value, Theme.body(), Theme.text());
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        v.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(c);
        p.add(v);
        return p;
    }

    private Card miniStat(String caption, String value, Color tone) {
        Card card = new Card(new BorderLayout()).pad(12, 14, 12, 14);
        JPanel inner = Ui.transparent(null);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        JLabel c = Ui.label(caption.toUpperCase(), Theme.font(10, Font.BOLD), Theme.textMuted());
        JLabel v = Ui.label(value, Theme.h1(), tone);
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        v.setAlignmentX(Component.LEFT_ALIGNMENT);
        inner.add(c);
        inner.add(Box.createRigidArea(new Dimension(0, 6)));
        inner.add(v);
        card.add(inner, BorderLayout.CENTER);
        return card;
    }
}
