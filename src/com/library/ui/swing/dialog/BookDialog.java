package com.library.ui.swing.dialog;

import com.library.AppContext;
import com.library.exception.LibraryException;
import com.library.model.Author;
import com.library.model.Book;
import com.library.model.Genre;
import com.library.ui.swing.component.Btn;
import com.library.ui.swing.component.InputField;
import com.library.ui.swing.component.Ui;
import com.library.util.Validators;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/** Create or edit a catalogue record. */
public class BookDialog extends BaseDialog {

    private final AppContext ctx;
    private final Book original;
    private boolean saved;

    private final InputField isbn = new InputField("978...", 18);
    private final InputField title = new InputField("Book title", 18);
    private final InputField subtitle = new InputField("Optional", 18);
    private final JComboBox<String> authorBox = new JComboBox<>();
    private final JComboBox<String> genreBox = new JComboBox<>();
    private final InputField publisher = new InputField("Publisher", 18);
    private final InputField year = new InputField("e.g. 2019", 18);
    private final InputField copies = new InputField("1", 18);
    private final InputField pages = new InputField("0", 18);
    private final InputField price = new InputField("0", 18);
    private final InputField language = new InputField("English", 18);
    private final InputField shelf = new InputField("e.g. CS-14", 18);
    private final InputField tags = new InputField("comma separated", 18);
    private final JTextArea description = new JTextArea(4, 20);
    private final JCheckBox referenceOnly = Ui.checkbox("Reference only (cannot be borrowed)");

    private List<Author> authors;
    private List<Genre> genres;

    public BookDialog(Window owner, AppContext ctx, Book book) {
        super(owner, book == null ? "Add a book" : "Edit book",
                book == null ? "Catalogue a new title" : book.getTitle(), 660, 640);
        this.ctx = ctx;
        this.original = book;

        authors = ctx.catalog().allAuthors();
        genres = ctx.catalog().allGenres();
        for (Author a : authors) authorBox.addItem(a.getFullName());
        for (Genre g : genres) genreBox.addItem(g.getName());
        Ui.styleCombo(authorBox);
        Ui.styleCombo(genreBox);

        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setFont(com.library.ui.swing.Theme.body());
        description.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(com.library.ui.swing.Theme.border()),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));

        addField("ISBN (10 or 13 digits)", isbn);
        addField("TITLE", title);
        addField("SUBTITLE", subtitle);
        addField("AUTHOR", authorBox);
        addField("GENRE", genreBox);
        addField("PUBLISHER", publisher);
        addField("PUBLICATION YEAR", year);
        addField("TOTAL COPIES", copies);
        addField("PAGES", pages);
        addField("PRICE (used to cap fines)", price);
        addField("LANGUAGE", language);
        addField("SHELF LOCATION", shelf);
        addField("TAGS", tags);
        addWide(Ui.field("DESCRIPTION", new JScrollPane(description)));
        addWide(referenceOnly);
        addFiller();

        if (book != null) populate(book);

        addCancel("Cancel");
        Btn save = Btn.primary(book == null ? "Add to catalogue" : "Save changes", "check");
        save.addActionListener(e -> save());
        addAction(save);
        getRootPane().setDefaultButton(save);
    }

    public boolean isSaved() { return saved; }

    private void populate(Book b) {
        isbn.setText(b.getIsbn());
        isbn.setEnabled(false);
        title.setText(b.getTitle());
        subtitle.setText(b.getSubtitle());
        if (!b.getAuthorIds().isEmpty()) {
            for (int i = 0; i < authors.size(); i++) {
                if (authors.get(i).getId().equals(b.getAuthorIds().get(0))) authorBox.setSelectedIndex(i);
            }
        }
        for (int i = 0; i < genres.size(); i++) {
            if (genres.get(i).getId().equals(b.getGenreId())) genreBox.setSelectedIndex(i);
        }
        publisher.setText(b.getPublisher());
        year.setText(b.getPublicationYear() == 0 ? "" : String.valueOf(b.getPublicationYear()));
        copies.setText(String.valueOf(b.getTotalCopies()));
        pages.setText(String.valueOf(b.getPageCount()));
        price.setText(String.valueOf(b.getPrice()));
        language.setText(b.getLanguage());
        shelf.setText(b.getShelfLocation());
        tags.setText(String.join(", ", b.getTags()));
        description.setText(b.getDescription());
        referenceOnly.setSelected(b.isReferenceOnly());
    }

    private void save() {
        clearError();
        try {
            Book book = original == null ? new Book() : copyOf(original);
            book.setIsbn(Validators.requireIsbn(isbn.getText()));
            book.setTitle(Validators.requireText(title.getText(), "Title"));
            book.setSubtitle(subtitle.getText());
            if (authorBox.getSelectedIndex() >= 0) {
                book.getAuthorIds().clear();
                book.addAuthorId(authors.get(authorBox.getSelectedIndex()).getId());
            }
            if (genreBox.getSelectedIndex() >= 0) {
                book.setGenreId(genres.get(genreBox.getSelectedIndex()).getId());
            }
            book.setPublisher(publisher.getText());
            if (!year.getText().isBlank()) {
                int y = Validators.requireCount(year.getText(), "Publication year");
                book.setPublicationDate(LocalDate.of(y, 1, 1));
            }
            book.setTotalCopies(Math.max(1, Validators.requireCount(copies.getText(), "Total copies")));
            book.setPageCount(Validators.requireCount(pages.getText(), "Pages"));
            book.setPrice(price.getText().isBlank() ? 0 : Double.parseDouble(price.getText().trim()));
            book.setLanguage(language.getText().isBlank() ? "English" : language.getText().trim());
            book.setShelfLocation(shelf.getText());
            book.setTags(tags.getText().isBlank() ? List.of()
                    : Arrays.stream(tags.getText().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
            book.setDescription(description.getText());
            book.setReferenceOnly(referenceOnly.isSelected());

            String actor = ctx.auth().current().getMember().getId();
            if (original == null) ctx.catalog().addBook(book, actor);
            else ctx.catalog().updateBook(book, actor);

            saved = true;
            dispose();
        } catch (LibraryException | NumberFormatException ex) {
            showError(ex.getMessage());
        }
    }

    private Book copyOf(Book b) {
        Book copy = new Book(b.getIsbn(), b.getTitle());
        copy.setAuthorIds(new java.util.ArrayList<>(b.getAuthorIds()));
        copy.setAvailableCopies(b.getAvailableCopies());
        copy.setTotalCopies(b.getTotalCopies());
        copy.setAddedOn(b.getAddedOn());
        return copy;
    }
}
