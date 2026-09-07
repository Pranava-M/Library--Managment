package com.library.ui.swing.page;

import com.library.AppContext;
import com.library.exception.LibraryException;
import com.library.model.Book;
import com.library.model.Genre;
import com.library.model.Permission;
import com.library.service.PageResult;
import com.library.service.SearchQuery;
import com.library.ui.swing.MainWindow;
import com.library.ui.swing.Page;
import com.library.ui.swing.Theme;
import com.library.ui.swing.component.*;
import com.library.ui.swing.dialog.BookDialog;
import com.library.ui.swing.dialog.BookDetailDialog;
import com.library.util.Money;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** Browse, filter, sort and page through the collection, and maintain its records. */
public class CatalogPage extends Page {

    private final SearchQuery query = new SearchQuery().setPageSize(14);
    private final InputField searchField = new InputField("Title, author, ISBN, publisher or tag", 30).icon("search");
    private final JComboBox<String> genreBox = new JComboBox<>();
    private final JComboBox<String> languageBox = new JComboBox<>();
    private final JComboBox<String> sortBox = Ui.combo("Relevance", "Title A-Z", "Newest", "Most borrowed", "Most available");
    private final JCheckBox availableOnly = Ui.checkbox("Available only");
    private final DefaultTableModel model = new DefaultTableModel(
            new String[] { "ISBN", "Title", "Author", "Genre", "Year", "Shelf", "Copies", "Status" }, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = Ui.table(model);
    private final JLabel pageLabel = Ui.muted("");
    private final List<Book> visible = new ArrayList<>();
    private List<Genre> genres = new ArrayList<>();

    public CatalogPage(AppContext ctx, MainWindow window) {
        super(ctx, window);
        buildUi();
    }

    @Override public String title() { return "Catalogue"; }

    @Override public String subtitle() { return "Search, filter and maintain the collection"; }

    private void buildUi() {
        Card card = new Card(new BorderLayout(0, Theme.GAP));
        card.add(buildToolbar(), BorderLayout.NORTH);

        Ui.setColumnWidths(table, 130, 300, 170, 130, 60, 80, 80, 110);
        table.getColumnModel().getColumn(7).setCellRenderer(Ui.pillRenderer(v -> switch (String.valueOf(v)) {
            case "Available" -> Theme.SUCCESS;
            case "All issued" -> Theme.DANGER;
            case "Reference" -> Theme.VIOLET;
            default -> Theme.WARNING;
        }));
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) openDetail();
            }
        });
        card.add(Ui.scroll(table), BorderLayout.CENTER);
        card.add(buildPager(), BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
    }

    private JPanel buildToolbar() {
        JPanel top = Ui.transparent(new BorderLayout(Theme.GAP, 10));

        searchField.addKeyListener(new KeyAdapter() {
            @Override public void keyReleased(KeyEvent e) {
                query.setText(searchField.getText()).setPage(1);
                reload();
            }
        });

        Ui.styleCombo(genreBox);
        Ui.styleCombo(languageBox);
        genreBox.addActionListener(e -> {
            int i = genreBox.getSelectedIndex();
            query.setGenreId(i <= 0 ? "" : genres.get(i - 1).getId()).setPage(1);
            reload();
        });
        languageBox.addActionListener(e -> {
            Object v = languageBox.getSelectedItem();
            query.setLanguage(v == null || "All languages".equals(v) ? "" : v.toString()).setPage(1);
            reload();
        });
        sortBox.addActionListener(e -> {
            query.setSort(switch (sortBox.getSelectedIndex()) {
                case 1 -> SearchQuery.Sort.TITLE;
                case 2 -> SearchQuery.Sort.NEWEST;
                case 3 -> SearchQuery.Sort.POPULARITY;
                case 4 -> SearchQuery.Sort.AVAILABILITY;
                default -> SearchQuery.Sort.RELEVANCE;
            }).setPage(1);
            reload();
        });
        availableOnly.addActionListener(e -> {
            query.setAvailableOnly(availableOnly.isSelected()).setPage(1);
            reload();
        });

        JPanel filters = Ui.row(10, searchField, genreBox, languageBox, sortBox, availableOnly);

        JPanel actions = Ui.rowRight(8);
        if (session().can(Permission.MANAGE_BOOKS)) {
            Btn add = Btn.primary("Add book", "plus");
            add.addActionListener(e -> openEditor(null));
            Btn edit = Btn.secondary("Edit", "edit");
            edit.addActionListener(e -> {
                Book b = selected();
                if (b != null) openEditor(b);
            });
            Btn remove = Btn.danger("Remove", "trash");
            remove.addActionListener(e -> removeSelected());
            actions.add(add);
            actions.add(edit);
            actions.add(remove);
        }
        if (session().can(Permission.EXPORT_DATA)) {
            Btn export = Btn.ghost("Export CSV", "download");
            export.addActionListener(e -> exportCsv());
            actions.add(export);
        }
        Btn detail = Btn.ghost("Details", "book");
        detail.addActionListener(e -> openDetail());
        actions.add(detail);

        top.add(filters, BorderLayout.WEST);
        top.add(actions, BorderLayout.EAST);
        return top;
    }

    private JPanel buildPager() {
        Btn prev = Btn.secondary("Previous", null).compact();
        Btn next = Btn.secondary("Next", null).compact();
        prev.addActionListener(e -> { query.setPage(query.getPage() - 1); reload(); });
        next.addActionListener(e -> { query.setPage(query.getPage() + 1); reload(); });
        JPanel p = Ui.transparent(new BorderLayout());
        p.add(pageLabel, BorderLayout.WEST);
        p.add(Ui.rowRight(8, prev, next), BorderLayout.EAST);
        return p;
    }

    /** Entry point used by the global search box in the top bar. */
    public void searchFor(String text) {
        searchField.setText(text);
        query.setText(text).setPage(1);
        reload();
    }

    @Override public void refresh() {
        genres = ctx.catalog().allGenres();
        String selectedGenre = (String) genreBox.getSelectedItem();
        genreBox.removeAllItems();
        genreBox.addItem("All genres");
        for (Genre g : genres) genreBox.addItem(g.getName());
        if (selectedGenre != null) genreBox.setSelectedItem(selectedGenre);

        String selectedLanguage = (String) languageBox.getSelectedItem();
        languageBox.removeAllItems();
        languageBox.addItem("All languages");
        for (String l : ctx.catalog().allLanguages()) languageBox.addItem(l);
        if (selectedLanguage != null) languageBox.setSelectedItem(selectedLanguage);

        reload();
    }

    private void reload() {
        PageResult<Book> result = ctx.catalog().search(query);
        model.setRowCount(0);
        visible.clear();
        for (Book b : result.items()) {
            visible.add(b);
            model.addRow(new Object[] {
                    b.getIsbn(),
                    b.getTitle(),
                    ctx.catalog().authorNames(b),
                    ctx.catalog().genreName(b),
                    b.getPublicationYear() == 0 ? "-" : b.getPublicationYear(),
                    b.getShelfLocation() == null ? "-" : b.getShelfLocation(),
                    b.getAvailableCopies() + " / " + b.getTotalCopies(),
                    statusOf(b)
            });
        }
        pageLabel.setText(result.totalItems() == 0
                ? "No titles match the current filters"
                : "Showing " + result.firstIndex() + "\u2013" + result.lastIndex()
                  + " of " + result.totalItems() + "  \u00b7  page " + result.page() + " of " + result.totalPages());
    }

    private String statusOf(Book b) {
        if (b.isReferenceOnly()) return "Reference";
        if (b.getAvailableCopies() == 0) return "All issued";
        if (b.getAvailableCopies() <= 1) return "Last copy";
        return "Available";
    }

    private Book selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            window.toast("Select a title first", Toast.Kind.INFO);
            return null;
        }
        return visible.get(table.convertRowIndexToModel(row));
    }

    private void openEditor(Book book) {
        BookDialog dialog = new BookDialog(window, ctx, book);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refresh();
            window.toast(book == null ? "Book added to the catalogue" : "Book updated", Toast.Kind.SUCCESS);
        }
    }

    private void openDetail() {
        Book b = selected();
        if (b != null) new BookDetailDialog(window, ctx, b).setVisible(true);
    }

    private void removeSelected() {
        Book b = selected();
        if (b == null) return;
        int choice = JOptionPane.showConfirmDialog(window,
                "Remove \"" + b.getTitle() + "\" from the catalogue?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) return;
        try {
            ctx.catalog().deleteBook(b.getIsbn(), actorId());
            refresh();
            window.toast("Removed from the catalogue", Toast.Kind.SUCCESS);
        } catch (LibraryException ex) {
            window.toast(ex.getMessage(), Toast.Kind.ERROR);
        }
    }

    private void exportCsv() {
        try {
            java.nio.file.Path path = ctx.io().exportBooks(java.nio.file.Path.of("exports", "catalogue.csv"));
            window.toast("Exported to " + path.toAbsolutePath(), Toast.Kind.SUCCESS);
        } catch (LibraryException ex) {
            window.toast(ex.getMessage(), Toast.Kind.ERROR);
        }
    }
}
