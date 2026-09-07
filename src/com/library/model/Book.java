package com.library.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * A catalogued title. Copies are tracked as a total and an available count,
 * and the difference between the two is the number currently on loan.
 */
public class Book {

    private String isbn;
    private String title;
    private String subtitle;
    private List<String> authorIds = new ArrayList<>();
    private String genreId;
    private LocalDate publicationDate;
    private int totalCopies = 1;
    private int availableCopies = 1;
    private String publisher;
    private int edition = 1;
    private String description;
    private String language = "English";
    private int pageCount;
    private boolean referenceOnly;
    private String shelfLocation;
    private double price;
    private List<String> tags = new ArrayList<>();
    private LocalDate addedOn = LocalDate.now();

    public Book() { }

    public Book(String isbn, String title) {
        this.isbn = isbn;
        this.title = title;
    }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getSubtitle() { return subtitle; }
    public void setSubtitle(String subtitle) { this.subtitle = subtitle; }

    public List<String> getAuthorIds() { return authorIds; }
    public void setAuthorIds(List<String> authorIds) { this.authorIds = authorIds == null ? new ArrayList<>() : authorIds; }
    public void addAuthorId(String id) { if (!authorIds.contains(id)) authorIds.add(id); }

    public String getGenreId() { return genreId; }
    public void setGenreId(String genreId) { this.genreId = genreId; }

    public LocalDate getPublicationDate() { return publicationDate; }
    public void setPublicationDate(LocalDate publicationDate) { this.publicationDate = publicationDate; }

    public int getPublicationYear() { return publicationDate == null ? 0 : publicationDate.getYear(); }

    public int getTotalCopies() { return totalCopies; }
    public void setTotalCopies(int totalCopies) { this.totalCopies = totalCopies; }

    public int getAvailableCopies() { return availableCopies; }
    public void setAvailableCopies(int availableCopies) { this.availableCopies = availableCopies; }

    public int getIssuedCopies() { return Math.max(0, totalCopies - availableCopies); }

    public boolean isAvailable() { return availableCopies > 0 && !referenceOnly; }

    public void checkOut() {
        if (availableCopies <= 0) throw new IllegalStateException("No copy available for " + title);
        availableCopies--;
    }

    public void checkIn() {
        if (availableCopies < totalCopies) availableCopies++;
    }

    public String getPublisher() { return publisher; }
    public void setPublisher(String publisher) { this.publisher = publisher; }

    public int getEdition() { return edition; }
    public void setEdition(int edition) { this.edition = edition; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public int getPageCount() { return pageCount; }
    public void setPageCount(int pageCount) { this.pageCount = pageCount; }

    public boolean isReferenceOnly() { return referenceOnly; }
    public void setReferenceOnly(boolean referenceOnly) { this.referenceOnly = referenceOnly; }

    public String getShelfLocation() { return shelfLocation; }
    public void setShelfLocation(String shelfLocation) { this.shelfLocation = shelfLocation; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags == null ? new ArrayList<>() : tags; }

    public LocalDate getAddedOn() { return addedOn; }
    public void setAddedOn(LocalDate addedOn) { this.addedOn = addedOn; }

    @Override public String toString() { return title + " (" + isbn + ")"; }
}
