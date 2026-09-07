package com.library.web;

import com.library.AppContext;
import com.library.exception.AccessDeniedException;
import com.library.exception.LibraryException;
import com.library.model.*;
import com.library.service.PageResult;
import com.library.service.ReportService;
import com.library.service.SearchQuery;
import com.library.util.AppLogger;
import com.library.util.Dates;
import com.library.util.Money;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The REST layer. Every endpoint delegates to the same services the desktop
 * interface uses, so no business rule is duplicated here.
 */
public class ApiRouter {

    private final AppContext ctx;
    private final WebServer server;

    public ApiRouter(AppContext ctx, WebServer server) {
        this.ctx = ctx;
        this.server = server;
    }

    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath().substring(4); // strip "/api"
        String method = exchange.getRequestMethod();
        Map<String, String> params = queryParams(exchange);

        try {
            if (path.equals("/login") && method.equals("POST")) { login(exchange); return; }
            if (path.equals("/logout")) { logout(exchange); return; }

            Session session = server.sessionFor(exchange);
            if (session == null) {
                WebServer.respond(exchange, 401, Json.obj("error", "Your session has expired. Please sign in again."));
                return;
            }

            Map<String, Object> body = method.equals("GET")
                    ? Map.of() : Json.parse(WebServer.readBody(exchange));

            Object result = route(path, method, params, body, session);
            WebServer.respond(exchange, 200, result);

        } catch (AccessDeniedException e) {
            WebServer.respond(exchange, 403, Json.obj("error", e.getMessage()));
        } catch (LibraryException e) {
            WebServer.respond(exchange, 400, Json.obj("error", e.getMessage()));
        } catch (Exception e) {
            AppLogger.error("API failure on " + path, e);
            WebServer.respond(exchange, 500, Json.obj("error", "Unexpected server error: " + e.getMessage()));
        }
    }

    private Object route(String path, String method, Map<String, String> q,
                         Map<String, Object> body, Session s) {
        String actor = s.getMember().getId();

        return switch (path) {
            case "/session" -> sessionPayload(s);
            case "/dashboard" -> dashboard();
            case "/books" -> method.equals("POST") ? saveBook(body, actor, true) : books(q);
            case "/books/update" -> saveBook(body, actor, false);
            case "/books/delete" -> {
                require(s, Permission.MANAGE_BOOKS);
                ctx.catalog().deleteBook(Json.str(body, "isbn"), actor);
                yield Json.obj("ok", true, "message", "Removed from the catalogue.");
            }
            case "/books/detail" -> bookDetail(q.getOrDefault("isbn", ""));
            case "/lookups" -> lookups();
            case "/members" -> method.equals("POST") ? saveMember(body, actor) : members(q);
            case "/members/renew" -> {
                require(s, Permission.MANAGE_MEMBERS);
                ctx.memberService().renewMembership(Json.str(body, "id"), 12, actor);
                yield Json.obj("ok", true, "message", "Membership extended by 12 months.");
            }
            case "/members/toggle" -> toggleMember(body, actor, s);
            case "/members/unlock" -> {
                require(s, Permission.MANAGE_MEMBERS);
                Member m = ctx.memberService().getMember(Json.str(body, "id"));
                ctx.auth().unlock(m, actor);
                yield Json.obj("ok", true, "message", m.getFullName() + " can sign in again.");
            }
            case "/loans" -> loans(q);
            case "/loans/issue" -> {
                require(s, Permission.ISSUE_LOAN);
                Loan l = ctx.circulation().issue(Json.str(body, "memberId").toUpperCase(),
                        Json.str(body, "isbn"), actor);
                yield Json.obj("ok", true, "message",
                        "Issued as " + l.getId() + ", due " + Dates.format(l.getDueDate()) + ".");
            }
            case "/loans/return" -> {
                require(s, Permission.RETURN_LOAN);
                Loan l = ctx.circulation().returnBook(Json.str(body, "id"), actor,
                        LoanStatus.of(Json.str(body, "condition", "RETURNED")));
                yield Json.obj("ok", true, "message", l.getFine() > 0
                        ? "Closed with a fine of " + Money.format(l.getFine()) + "."
                        : "Returned with no fine.");
            }
            case "/loans/renew" -> {
                require(s, Permission.RENEW_LOAN);
                Loan l = ctx.circulation().renew(Json.str(body, "id"), actor);
                yield Json.obj("ok", true, "message", "Renewed until " + Dates.format(l.getDueDate()) + ".");
            }
            case "/eligibility" -> eligibility(q);
            case "/reservations" -> reservations(q);
            case "/reservations/place" -> {
                require(s, Permission.PLACE_RESERVATION);
                Reservation r = ctx.circulation().reserve(Json.str(body, "memberId").toUpperCase(),
                        Json.str(body, "isbn"), actor);
                yield Json.obj("ok", true, "message", "Placed at position " + r.getQueuePosition() + ".");
            }
            case "/reservations/cancel" -> {
                require(s, Permission.MANAGE_RESERVATIONS);
                ctx.circulation().cancelReservation(Json.str(body, "id"), actor);
                yield Json.obj("ok", true, "message", "Reservation cancelled.");
            }
            case "/reservations/sweep" -> {
                int n = ctx.circulation().expireStaleReservations(actor);
                yield Json.obj("ok", true, "message", n + " stale hold(s) expired.");
            }
            case "/fines" -> fines();
            case "/fines/pay" -> {
                require(s, Permission.COLLECT_FINE);
                ctx.circulation().payFine(Json.str(body, "memberId"), null,
                        Json.num(body, "amount", 0), Json.str(body, "method", "CASH"), actor);
                yield Json.obj("ok", true, "message", "Receipt issued.");
            }
            case "/fines/waive" -> {
                require(s, Permission.WAIVE_FINE);
                ctx.circulation().waiveFine(Json.str(body, "memberId"), Json.num(body, "amount", 0),
                        Json.str(body, "reason", "Goodwill"), actor);
                yield Json.obj("ok", true, "message", "Amount waived.");
            }
            case "/reports" -> reports();
            case "/notifications" -> notifications();
            case "/notifications/read" -> {
                ctx.notifier().markAllRead();
                yield Json.obj("ok", true, "message", "All notifications marked read.");
            }
            case "/audit" -> audit(s);
            case "/tools/backup" -> {
                require(s, Permission.MANAGE_SETTINGS);
                yield Json.obj("ok", true, "message",
                        "Backup written to " + ctx.backups().backup(actor).toAbsolutePath());
            }
            case "/tools/export" -> {
                require(s, Permission.EXPORT_DATA);
                ctx.io().exportBooks(java.nio.file.Path.of("exports", "catalogue.csv"));
                ctx.io().exportMembers(java.nio.file.Path.of("exports", "members.csv"));
                ctx.io().exportLoans(java.nio.file.Path.of("exports", "loans.csv"));
                yield Json.obj("ok", true, "message", "Three CSV files written to the exports folder.");
            }
            case "/tools/sweep" -> Json.obj("ok", true,
                    "message", ctx.notifier().runChecks() + " new alert(s) raised.");
            case "/settings" -> settings(s);
            default -> throw new LibraryException("Unknown endpoint: " + path);
        };
    }

    private void require(Session s, Permission p) {
        com.library.security.AccessControl.require(s, p);
    }

    // ------------------------------------------------------------------- auth

    private void login(HttpExchange exchange) throws IOException {
        Map<String, Object> body = Json.parse(WebServer.readBody(exchange));
        try {
            Session session = ctx.auth().login(Json.str(body, "email"), Json.str(body, "password"));
            String token = server.createSession(session);
            exchange.getResponseHeaders().add("Set-Cookie",
                    "athenaeum=" + token + "; Path=/; HttpOnly; SameSite=Strict");
            ctx.startup();
            WebServer.respond(exchange, 200, sessionPayload(session));
        } catch (LibraryException e) {
            WebServer.respond(exchange, 401, Json.obj("error", e.getMessage()));
        }
    }

    private void logout(HttpExchange exchange) throws IOException {
        server.endSession(exchange);
        exchange.getResponseHeaders().add("Set-Cookie", "athenaeum=; Path=/; Max-Age=0");
        WebServer.respond(exchange, 200, Json.obj("ok", true));
    }

    private Map<String, Object> sessionPayload(Session s) {
        List<String> permissions = new ArrayList<>();
        for (Permission p : s.getRole().permissions()) permissions.add(p.name());
        Member m = s.getMember();
        return Json.obj(
                "id", m.getId(),
                "name", m.getFullName(),
                "initials", m.getInitials(),
                "email", m.getEmail(),
                "role", s.getRole().label(),
                "category", m.getType().label(),
                "lastLogin", Dates.format(m.getLastLogin()),
                "permissions", permissions);
    }

    // -------------------------------------------------------------- dashboard

    private Map<String, Object> dashboard() {
        ctx.circulation().refreshOverdueState();
        ReportService.Kpis k = ctx.reports().kpis();

        List<Object> overdue = new ArrayList<>();
        for (Loan l : ctx.circulation().overdueLoans().stream().limit(8).toList()) {
            overdue.add(Json.obj(
                    "id", l.getId(),
                    "title", titleOf(l.getIsbn()),
                    "member", nameOf(l.getMemberId()),
                    "due", Dates.format(l.getDueDate()),
                    "daysLate", l.getDaysOverdue(),
                    "fine", Money.format(l.getFine())));
        }

        List<Object> activity = new ArrayList<>();
        for (AuditEntry a : ctx.audit().latest(7)) {
            activity.add(Json.obj("action", a.getAction(), "entity", a.getEntity(),
                    "detail", a.getDetail(), "at", Dates.format(a.getAt())));
        }

        return Json.obj(
                "kpis", Json.obj(
                        "titles", k.titles(), "totalCopies", k.totalCopies(),
                        "availableCopies", k.availableCopies(), "members", k.members(),
                        "activeMembers", k.activeMembers(), "openLoans", k.openLoans(),
                        "overdueLoans", k.overdueLoans(), "reservations", k.reservations(),
                        "outstandingFines", Money.format(k.outstandingFines()),
                        "collectedThisMonth", Money.format(k.collectedThisMonth()),
                        "utilisation", Math.round(ctx.reports().utilisationRate())),
                "issued", metrics(ctx.reports().circulationTrend(6)),
                "returned", metrics(ctx.reports().returnTrend(6)),
                "genres", metrics(ctx.reports().genreDistribution()),
                "topBooks", metrics(ctx.reports().topBooks(5)),
                "overdue", overdue,
                "activity", activity,
                "today", Dates.format(Dates.today()));
    }

    private List<Object> metrics(List<ReportService.Metric> list) {
        List<Object> out = new ArrayList<>();
        for (ReportService.Metric m : list) out.add(Json.obj("label", m.label(), "value", m.value()));
        return out;
    }

    // -------------------------------------------------------------- catalogue

    private Map<String, Object> books(Map<String, String> q) {
        SearchQuery query = new SearchQuery()
                .setText(q.getOrDefault("q", ""))
                .setGenreId(q.getOrDefault("genre", ""))
                .setLanguage(q.getOrDefault("language", ""))
                .setAvailableOnly("true".equals(q.get("available")))
                .setPage((int) parse(q.get("page"), 1))
                .setPageSize((int) parse(q.get("size"), 12));
        query.setSort(switch (q.getOrDefault("sort", "")) {
            case "title" -> SearchQuery.Sort.TITLE;
            case "newest" -> SearchQuery.Sort.NEWEST;
            case "popular" -> SearchQuery.Sort.POPULARITY;
            case "available" -> SearchQuery.Sort.AVAILABILITY;
            default -> SearchQuery.Sort.RELEVANCE;
        });

        PageResult<Book> result = ctx.catalog().search(query);
        List<Object> items = new ArrayList<>();
        for (Book b : result.items()) items.add(bookJson(b));

        return Json.obj("items", items, "page", result.page(), "totalPages", result.totalPages(),
                "totalItems", result.totalItems(), "from", result.firstIndex(), "to", result.lastIndex());
    }

    private Map<String, Object> bookJson(Book b) {
        return Json.obj(
                "isbn", b.getIsbn(), "title", b.getTitle(),
                "author", ctx.catalog().authorNames(b), "genre", ctx.catalog().genreName(b),
                "year", b.getPublicationYear() == 0 ? "-" : String.valueOf(b.getPublicationYear()),
                "publisher", b.getPublisher() == null ? "-" : b.getPublisher(),
                "shelf", b.getShelfLocation() == null ? "-" : b.getShelfLocation(),
                "language", b.getLanguage(),
                "available", b.getAvailableCopies(), "total", b.getTotalCopies(),
                "price", Money.format(b.getPrice()),
                "status", b.isReferenceOnly() ? "Reference"
                        : b.getAvailableCopies() == 0 ? "All issued"
                        : b.getAvailableCopies() == 1 ? "Last copy" : "Available");
    }

    private Map<String, Object> bookDetail(String isbn) {
        Book b = ctx.catalog().getBook(isbn);
        List<Object> queue = new ArrayList<>();
        for (Reservation r : ctx.reservations().queueFor(isbn)) {
            queue.add(Json.obj("position", r.getQueuePosition(), "member", nameOf(r.getMemberId()),
                    "status", r.getStatus().label()));
        }
        List<Object> holders = new ArrayList<>();
        for (Loan l : ctx.loans().findByBook(isbn)) {
            if (!l.isOpen()) continue;
            holders.add(Json.obj("member", nameOf(l.getMemberId()), "due", Dates.format(l.getDueDate()),
                    "overdue", l.isOverdue()));
        }
        List<Object> also = new ArrayList<>();
        for (Book r : ctx.catalog().recommendations(isbn, 4)) {
            also.add(Json.obj("title", r.getTitle(), "author", ctx.catalog().authorNames(r)));
        }
        Map<String, Object> json = bookJson(b);
        json.put("description", b.getDescription() == null ? "" : b.getDescription());
        json.put("pages", b.getPageCount());
        json.put("addedOn", Dates.format(b.getAddedOn()));
        json.put("timesBorrowed", ctx.loans().findByBook(isbn).size());
        json.put("queue", queue);
        json.put("holders", holders);
        json.put("also", also);
        return json;
    }

    private Map<String, Object> saveBook(Map<String, Object> body, String actor, boolean create) {
        Book b = create ? new Book() : ctx.catalog().getBook(Json.str(body, "isbn"));
        b.setIsbn(Json.str(body, "isbn"));
        b.setTitle(Json.str(body, "title"));
        b.setPublisher(Json.str(body, "publisher"));
        b.setLanguage(Json.str(body, "language", "English"));
        b.setShelfLocation(Json.str(body, "shelf"));
        b.setDescription(Json.str(body, "description"));
        b.setPageCount((int) Json.num(body, "pages", 0));
        b.setPrice(Json.num(body, "price", 0));
        b.setTotalCopies(Math.max(1, (int) Json.num(body, "copies", 1)));
        b.setReferenceOnly(Json.bool(body, "referenceOnly"));
        int year = (int) Json.num(body, "year", 0);
        if (year > 0) b.setPublicationDate(LocalDate.of(year, 1, 1));

        String authorId = Json.str(body, "authorId");
        if (!authorId.isEmpty()) {
            b.getAuthorIds().clear();
            b.addAuthorId(authorId);
        }
        String genreId = Json.str(body, "genreId");
        if (!genreId.isEmpty()) b.setGenreId(genreId);

        if (create) ctx.catalog().addBook(b, actor);
        else ctx.catalog().updateBook(b, actor);
        return Json.obj("ok", true, "message", create ? "Book added to the catalogue." : "Book updated.");
    }

    private Map<String, Object> lookups() {
        List<Object> authors = new ArrayList<>();
        for (Author a : ctx.catalog().allAuthors()) authors.add(Json.obj("id", a.getId(), "name", a.getFullName()));
        List<Object> genres = new ArrayList<>();
        for (Genre g : ctx.catalog().allGenres()) genres.add(Json.obj("id", g.getId(), "name", g.getName()));
        List<Object> types = new ArrayList<>();
        for (MemberType t : MemberType.values()) {
            types.add(Json.obj("id", t.name(), "name", t.label(), "maxBooks", t.maxBooks(),
                    "loanDays", t.loanDays(), "finePerDay", Money.format(t.finePerDay()),
                    "renewals", t.maxRenewals()));
        }
        List<Object> roles = new ArrayList<>();
        for (Role r : Role.values()) roles.add(Json.obj("id", r.name(), "name", r.label()));
        return Json.obj("authors", authors, "genres", genres, "languages", ctx.catalog().allLanguages(),
                "memberTypes", types, "roles", roles);
    }

    // ---------------------------------------------------------------- members

    private Map<String, Object> members(Map<String, String> q) {
        String text = q.getOrDefault("q", "").toLowerCase();
        String filter = q.getOrDefault("filter", "all");
        List<Object> items = new ArrayList<>();
        for (Member m : ctx.memberService().allMembers()) {
            if (!text.isEmpty() && !(m.getFullName() + " " + m.getEmail() + " " + m.getId())
                    .toLowerCase().contains(text)) continue;
            if (filter.equals("active") && !m.isActive()) continue;
            if (filter.equals("fines") && m.getOutstandingFine() <= 0) continue;
            if (filter.equals("expired") && !m.isMembershipExpired()) continue;
            if (filter.equals("locked") && !m.isLocked()) continue;
            items.add(Json.obj(
                    "id", m.getId(), "name", m.getFullName(), "initials", m.getInitials(),
                    "email", m.getEmail(), "phone", m.getPhone() == null ? "-" : m.getPhone(),
                    "category", m.getType().label(), "role", m.getRole().label(),
                    "books", ctx.memberService().borrowingSummary(m),
                    "fine", Money.format(m.getOutstandingFine()),
                    "expires", Dates.format(m.getMembershipExpiry()),
                    "active", m.isActive(),
                    "status", m.isLocked() ? "Locked" : !m.isActive() ? "Inactive"
                            : m.isMembershipExpired() ? "Expired" : "Active"));
        }
        return Json.obj("items", items, "count", items.size());
    }

    private Map<String, Object> saveMember(Map<String, Object> body, String actor) {
        String id = Json.str(body, "id");
        boolean create = id.isEmpty();
        Member m = create ? new Member() : ctx.memberService().getMember(id);
        m.setFirstName(Json.str(body, "firstName"));
        m.setLastName(Json.str(body, "lastName"));
        m.setEmail(Json.str(body, "email"));
        m.setPhone(Json.str(body, "phone"));
        m.setAddress(Json.str(body, "address"));
        m.setType(MemberType.of(Json.str(body, "type", "STUDENT")));
        m.setRole(Role.of(Json.str(body, "role", "MEMBER")));
        String expiry = Json.str(body, "expires");
        if (!expiry.isBlank()) m.setMembershipExpiry(LocalDate.parse(expiry));

        if (create) ctx.memberService().register(m, Json.str(body, "password"), actor);
        else ctx.memberService().update(m, actor);
        return Json.obj("ok", true, "message", create ? "Member registered." : "Member updated.");
    }

    private Map<String, Object> toggleMember(Map<String, Object> body, String actor, Session s) {
        require(s, Permission.MANAGE_MEMBERS);
        Member m = ctx.memberService().getMember(Json.str(body, "id"));
        if (m.isActive()) {
            ctx.memberService().deactivate(m.getId(), actor);
            return Json.obj("ok", true, "message", "Account deactivated.");
        }
        ctx.memberService().activate(m.getId(), actor);
        return Json.obj("ok", true, "message", "Account reactivated.");
    }

    // ------------------------------------------------------------ circulation

    private Map<String, Object> loans(Map<String, String> q) {
        ctx.circulation().refreshOverdueState();
        String filter = q.getOrDefault("filter", "open");
        String text = q.getOrDefault("q", "").toLowerCase();
        List<Loan> source = switch (filter) {
            case "overdue" -> ctx.circulation().overdueLoans();
            case "week" -> ctx.loans().findDueBetween(Dates.today(), Dates.today().plusDays(7));
            case "all" -> ctx.loans().findAll();
            default -> ctx.circulation().openLoans();
        };
        List<Object> items = new ArrayList<>();
        for (Loan l : source) {
            String title = titleOf(l.getIsbn());
            String member = nameOf(l.getMemberId());
            if (!text.isEmpty() && !(l.getId() + " " + title + " " + member).toLowerCase().contains(text)) continue;
            items.add(Json.obj(
                    "id", l.getId(), "title", title, "member", member,
                    "issued", Dates.format(l.getIssueDate()), "due", Dates.format(l.getDueDate()),
                    "renewals", l.getRenewals(), "fine", Money.format(l.getFine()),
                    "status", l.getStatus().label(), "open", l.isOpen()));
        }
        return Json.obj("items", items, "count", items.size());
    }

    /** Runs the borrowing rules for the issue desk without committing anything. */
    private Map<String, Object> eligibility(Map<String, String> q) {
        String memberKey = q.getOrDefault("member", "").trim();
        String bookKey = q.getOrDefault("book", "").trim();

        Member member = memberKey.isEmpty() ? null : ctx.members().findById(memberKey.toUpperCase())
                .or(() -> ctx.members().findByEmail(memberKey))
                .or(() -> ctx.members().findFirst(m -> m.getFullName().equalsIgnoreCase(memberKey)))
                .orElse(null);
        Book book = bookKey.isEmpty() ? null : ctx.books().findById(bookKey.replaceAll("[\\s-]", ""))
                .or(() -> ctx.books().findFirst(b -> b.getTitle().equalsIgnoreCase(bookKey)))
                .or(() -> ctx.books().findFirst(b -> b.getTitle().toLowerCase().contains(bookKey.toLowerCase())))
                .orElse(null);

        Map<String, Object> out = Json.obj();
        out.put("member", member == null ? null : Json.obj(
                "id", member.getId(), "name", member.getFullName(),
                "summary", member.getType().label() + " \u00b7 holding "
                        + ctx.memberService().borrowingSummary(member)
                        + " \u00b7 fine " + Money.format(member.getOutstandingFine())));
        out.put("book", book == null ? null : Json.obj(
                "isbn", book.getIsbn(), "title", book.getTitle(),
                "summary", book.getAvailableCopies() + " of " + book.getTotalCopies() + " on the shelf"));

        if (member != null && book != null) {
            try {
                ctx.circulation().assertCanBorrow(member, book);
                out.put("allowed", true);
                out.put("message", "Ready to issue \u00b7 due "
                        + Dates.format(Dates.today().plusDays(member.getType().loanDays())));
            } catch (LibraryException e) {
                out.put("allowed", false);
                out.put("message", e.getMessage());
                out.put("canReserve", book.getAvailableCopies() == 0 && !book.isReferenceOnly());
            }
        }
        return out;
    }

    private Map<String, Object> reservations(Map<String, String> q) {
        String filter = q.getOrDefault("filter", "pending");
        List<Reservation> source = filter.equals("all")
                ? ctx.reservations().findAll() : ctx.reservations().findPending();
        List<Object> items = new ArrayList<>();
        for (Reservation r : source) {
            if (filter.equals("ready") && r.getStatus() != ReservationStatus.READY) continue;
            items.add(Json.obj(
                    "id", r.getId(), "title", titleOf(r.getIsbn()), "isbn", r.getIsbn(),
                    "member", nameOf(r.getMemberId()), "memberId", r.getMemberId(),
                    "placed", Dates.format(r.getPlacedAt()), "position", r.getQueuePosition(),
                    "ready", Dates.format(r.getReadyOn()), "expires", Dates.format(r.getExpiresOn()),
                    "status", r.getStatus().label()));
        }
        List<Reservation> pending = ctx.reservations().findPending();
        long ready = pending.stream().filter(r -> r.getStatus() == ReservationStatus.READY).count();
        Map<String, Long> byTitle = new HashMap<>();
        for (Reservation r : pending) byTitle.merge(r.getIsbn(), 1L, Long::sum);
        return Json.obj("items", items, "pending", pending.size(), "ready", ready,
                "longestQueue", byTitle.values().stream().mapToLong(Long::longValue).max().orElse(0),
                "titlesAffected", byTitle.size());
    }

    // ------------------------------------------------------------------ fines

    private Map<String, Object> fines() {
        ctx.circulation().refreshOverdueState();
        List<Object> debtors = new ArrayList<>();
        for (Member m : ctx.members().findWithFines()) {
            long overdue = ctx.loans().findOpenByMember(m.getId()).stream().filter(Loan::isOverdue).count();
            debtors.add(Json.obj("id", m.getId(), "name", m.getFullName(), "category", m.getType().label(),
                    "openLoans", ctx.loans().findOpenByMember(m.getId()).size(), "overdue", overdue,
                    "amount", Money.format(m.getOutstandingFine()), "raw", m.getOutstandingFine()));
        }
        List<Object> receipts = new ArrayList<>();
        for (Payment p : ctx.payments().recent(25)) {
            receipts.add(Json.obj("id", p.getId(), "member", nameOf(p.getMemberId()),
                    "loan", p.getLoanId() == null || p.getLoanId().isBlank() ? "-" : p.getLoanId(),
                    "amount", Money.format(p.getAmount()),
                    "method", p.isWaiver() ? "Waiver" : p.getMethod(),
                    "at", Dates.format(p.getPaidAt())));
        }
        return Json.obj("debtors", debtors, "receipts", receipts,
                "outstanding", Money.format(ctx.members().stream().mapToDouble(Member::getOutstandingFine).sum()),
                "thisMonth", Money.format(ctx.payments().collectedSince(Dates.today().withDayOfMonth(1))),
                "allTime", Money.format(ctx.payments().totalCollected()),
                "waived", Money.format(ctx.payments().totalWaived()));
    }

    // ---------------------------------------------------------------- reports

    private Map<String, Object> reports() {
        ReportService r = ctx.reports();
        return Json.obj(
                "utilisation", Math.round(r.utilisationRate()),
                "onTime", Math.round(r.onTimeReturnRate()),
                "averageLoan", String.format("%.1f", r.averageLoanDurationDays()),
                "collectionValue", Money.format(r.collectionValue()),
                "issued", metrics(r.circulationTrend(6)),
                "returned", metrics(r.returnTrend(6)),
                "topBooks", metrics(r.topBooks(7)),
                "topMembers", metrics(r.topMembers(7)),
                "membersByType", metrics(r.membersByType()),
                "loanStatus", metrics(r.loanStatusBreakdown()),
                "demand", metrics(r.acquisitionSuggestions(5)),
                "genres", metrics(r.genreDistribution()));
    }

    private Map<String, Object> notifications() {
        List<Object> items = new ArrayList<>();
        for (Notification n : ctx.notifier().latest(20)) {
            items.add(Json.obj("id", n.getId(), "type", n.getType().name(), "label", n.getType().label(),
                    "title", n.getTitle(), "message", n.getMessage(),
                    "at", Dates.format(n.getCreatedAt()), "read", n.isRead()));
        }
        return Json.obj("items", items, "unread", ctx.notifier().unreadCount());
    }

    private Map<String, Object> audit(Session s) {
        List<Object> items = new ArrayList<>();
        if (s.can(Permission.VIEW_AUDIT)) {
            for (AuditEntry a : ctx.audit().latest(150)) {
                items.add(Json.obj("at", Dates.format(a.getAt()), "actor", a.getActorId(),
                        "action", a.getAction(), "entity", a.getEntity(),
                        "reference", a.getEntityId(), "detail", a.getDetail()));
            }
        }
        return Json.obj("items", items, "allowed", s.can(Permission.VIEW_AUDIT));
    }

    private Map<String, Object> settings(Session s) {
        Map<String, Object> out = sessionPayload(s);
        out.put("dataFolder", ctx.store().directory().toAbsolutePath().toString());
        out.put("fineLimit", Money.format(com.library.service.CirculationService.FINE_BORROWING_LIMIT));
        out.put("pickupDays", com.library.service.CirculationService.RESERVATION_PICKUP_DAYS);
        return out;
    }

    // ---------------------------------------------------------------- helpers

    private String titleOf(String isbn) {
        return ctx.books().findById(isbn).map(Book::getTitle).orElse(isbn);
    }

    private String nameOf(String memberId) {
        return ctx.members().findById(memberId).map(Member::getFullName).orElse(memberId);
    }

    private double parse(String value, double fallback) {
        try { return Double.parseDouble(value); } catch (Exception e) { return fallback; }
    }

    private Map<String, String> queryParams(HttpExchange exchange) {
        Map<String, String> params = new HashMap<>();
        String raw = exchange.getRequestURI().getRawQuery();
        if (raw == null) return params;
        for (String pair : raw.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) {
                params.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
            }
        }
        return params;
    }
}
