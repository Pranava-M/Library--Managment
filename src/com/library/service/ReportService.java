package com.library.service;

import com.library.model.*;
import com.library.repository.*;
import com.library.util.Dates;

import java.time.LocalDate;
import java.util.*;

/** Aggregations that feed the dashboard cards, the charts and the reports page. */
public class ReportService {

    /** A label plus a numeric value, which is all any chart in the UI needs. */
    public record Metric(String label, double value) { }

    /** The headline figures shown across the top of the dashboard. */
    public record Kpis(int titles, int totalCopies, int availableCopies, int members, int activeMembers,
                       int openLoans, int overdueLoans, int reservations, double outstandingFines,
                       double collectedThisMonth) { }

    private final BookRepository books;
    private final MemberRepository members;
    private final LoanRepository loans;
    private final ReservationRepository reservations;
    private final PaymentRepository payments;
    private final AuthorRepository authors;
    private final GenreRepository genres;

    public ReportService(BookRepository books, MemberRepository members, LoanRepository loans,
                         ReservationRepository reservations, PaymentRepository payments,
                         AuthorRepository authors, GenreRepository genres) {
        this.books = books;
        this.members = members;
        this.loans = loans;
        this.reservations = reservations;
        this.payments = payments;
        this.authors = authors;
        this.genres = genres;
    }

    public Kpis kpis() {
        LocalDate monthStart = Dates.today().withDayOfMonth(1);
        return new Kpis(
                (int) books.count(),
                books.totalCopies(),
                books.availableCopies(),
                (int) members.count(),
                members.findActive().size(),
                loans.findOpen().size(),
                loans.findOverdue().size(),
                reservations.findPending().size(),
                members.stream().mapToDouble(Member::getOutstandingFine).sum(),
                payments.collectedSince(monthStart));
    }

    /** Most borrowed titles over the whole history. */
    public List<Metric> topBooks(int limit) {
        Map<String, Integer> tally = new HashMap<>();
        for (Loan l : loans.findAll()) tally.merge(l.getIsbn(), 1, Integer::sum);
        return tally.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(limit)
                .map(e -> new Metric(shortTitle(e.getKey()), e.getValue()))
                .toList();
    }

    /** How the collection is distributed across genres, by number of copies. */
    public List<Metric> genreDistribution() {
        Map<String, Integer> tally = new LinkedHashMap<>();
        for (Book b : books.findAll()) {
            tally.merge(genres.nameOf(b.getGenreId()), b.getTotalCopies(), Integer::sum);
        }
        return tally.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .map(e -> new Metric(e.getKey(), e.getValue()))
                .toList();
    }

    /** Issues per month for the trailing window, used by the line chart. */
    public List<Metric> circulationTrend(int monthsBack) {
        List<Metric> series = new ArrayList<>();
        LocalDate cursor = Dates.today().withDayOfMonth(1).minusMonths(monthsBack - 1L);
        for (int i = 0; i < monthsBack; i++) {
            LocalDate start = cursor;
            LocalDate end = cursor.plusMonths(1);
            long count = loans.stream()
                    .filter(l -> l.getIssueDate() != null
                            && !l.getIssueDate().isBefore(start) && l.getIssueDate().isBefore(end))
                    .count();
            series.add(new Metric(Dates.monthLabel(start), count));
            cursor = end;
        }
        return series;
    }

    /** Returns per month, so the trend chart can compare issues against returns. */
    public List<Metric> returnTrend(int monthsBack) {
        List<Metric> series = new ArrayList<>();
        LocalDate cursor = Dates.today().withDayOfMonth(1).minusMonths(monthsBack - 1L);
        for (int i = 0; i < monthsBack; i++) {
            LocalDate start = cursor;
            LocalDate end = cursor.plusMonths(1);
            long count = loans.stream()
                    .filter(l -> l.getReturnDate() != null
                            && !l.getReturnDate().isBefore(start) && l.getReturnDate().isBefore(end))
                    .count();
            series.add(new Metric(Dates.monthLabel(start), count));
            cursor = end;
        }
        return series;
    }

    /** Busiest readers, by number of loans taken. */
    public List<Metric> topMembers(int limit) {
        Map<String, Integer> tally = new HashMap<>();
        for (Loan l : loans.findAll()) tally.merge(l.getMemberId(), 1, Integer::sum);
        return tally.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(limit)
                .map(e -> new Metric(members.findById(e.getKey()).map(Member::getFullName).orElse(e.getKey()), e.getValue()))
                .toList();
    }

    /** Spread of members across the four categories. */
    public List<Metric> membersByType() {
        Map<String, Integer> tally = new LinkedHashMap<>();
        for (MemberType t : MemberType.values()) tally.put(t.label(), 0);
        for (Member m : members.findAll()) tally.merge(m.getType().label(), 1, Integer::sum);
        return tally.entrySet().stream().map(e -> new Metric(e.getKey(), e.getValue())).toList();
    }

    /** Loan outcomes, which shows how healthy circulation is at a glance. */
    public List<Metric> loanStatusBreakdown() {
        Map<String, Integer> tally = new LinkedHashMap<>();
        for (LoanStatus s : LoanStatus.values()) tally.put(s.label(), 0);
        for (Loan l : loans.findAll()) tally.merge(l.getStatus().label(), 1, Integer::sum);
        return tally.entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .map(e -> new Metric(e.getKey(), e.getValue()))
                .toList();
    }

    /** Titles with nothing on the shelf and at least one person waiting. */
    public List<Metric> acquisitionSuggestions(int limit) {
        Map<String, Integer> demand = new HashMap<>();
        for (Reservation r : reservations.findPending()) demand.merge(r.getIsbn(), 1, Integer::sum);
        return demand.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(limit)
                .map(e -> new Metric(shortTitle(e.getKey()), e.getValue()))
                .toList();
    }

    public double averageLoanDurationDays() {
        List<Loan> closed = loans.findWhere(l -> l.getReturnDate() != null && l.getIssueDate() != null);
        if (closed.isEmpty()) return 0;
        return closed.stream()
                .mapToLong(l -> Dates.daysBetween(l.getIssueDate(), l.getReturnDate()))
                .average().orElse(0);
    }

    public double collectionValue() {
        return books.stream().mapToDouble(b -> b.getPrice() * b.getTotalCopies()).sum();
    }

    public double utilisationRate() {
        int total = books.totalCopies();
        return total == 0 ? 0 : (total - books.availableCopies()) * 100.0 / total;
    }

    public double onTimeReturnRate() {
        List<Loan> closed = loans.findWhere(l -> l.getReturnDate() != null);
        if (closed.isEmpty()) return 100;
        long onTime = closed.stream().filter(l -> l.getDaysOverdue() == 0).count();
        return onTime * 100.0 / closed.size();
    }

    private String shortTitle(String isbn) {
        String title = books.findById(isbn).map(Book::getTitle).orElse(isbn);
        return title.length() > 26 ? title.substring(0, 24) + "\u2026" : title;
    }
}
