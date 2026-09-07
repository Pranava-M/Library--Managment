package com.library;

import com.library.repository.*;
import com.library.service.*;
import com.library.util.AppLogger;

import java.util.concurrent.TimeUnit;

/**
 * Composition root. Every repository and service is created and wired here once,
 * which keeps the rest of the code free of construction details.
 */
public final class AppContext {

    private static AppContext instance;

    private final DataStore store;

    private final BookRepository bookRepository;
    private final AuthorRepository authorRepository;
    private final GenreRepository genreRepository;
    private final MemberRepository memberRepository;
    private final LoanRepository loanRepository;
    private final ReservationRepository reservationRepository;
    private final PaymentRepository paymentRepository;
    private final NotificationRepository notificationRepository;
    private final AuditRepository auditRepository;

    private final AuditService auditService;
    private final AuthService authService;
    private final CatalogService catalogService;
    private final MemberService memberService;
    private final NotificationService notificationService;
    private final CirculationService circulationService;
    private final ReportService reportService;
    private final ImportExportService importExportService;
    private final BackupService backupService;

    private AppContext(String dataDirectory) {
        store = new DataStore(dataDirectory);

        bookRepository = new BookRepository(store);
        authorRepository = new AuthorRepository(store);
        genreRepository = new GenreRepository(store);
        memberRepository = new MemberRepository(store);
        loanRepository = new LoanRepository(store);
        reservationRepository = new ReservationRepository(store);
        paymentRepository = new PaymentRepository(store);
        notificationRepository = new NotificationRepository(store);
        auditRepository = new AuditRepository(store);

        for (Repository<?> r : new Repository<?>[] {
                bookRepository, authorRepository, genreRepository, memberRepository, loanRepository,
                reservationRepository, paymentRepository, notificationRepository, auditRepository }) {
            r.load();
        }

        auditService = new AuditService(auditRepository);
        authService = new AuthService(memberRepository, auditService);
        catalogService = new CatalogService(bookRepository, authorRepository, genreRepository, loanRepository, auditService);
        memberService = new MemberService(memberRepository, loanRepository, auditService);
        notificationService = new NotificationService(notificationRepository, loanRepository, memberRepository);
        circulationService = new CirculationService(bookRepository, memberRepository, loanRepository,
                reservationRepository, paymentRepository, notificationService, auditService);
        reportService = new ReportService(bookRepository, memberRepository, loanRepository,
                reservationRepository, paymentRepository, authorRepository, genreRepository);
        importExportService = new ImportExportService(bookRepository, memberRepository, loanRepository,
                catalogService, auditService);
        backupService = new BackupService(store, auditService);

        AppLogger.info("Context ready: " + bookRepository.count() + " titles, "
                + memberRepository.count() + " members, " + loanRepository.count() + " loans");
    }

    public static synchronized AppContext get() {
        if (instance == null) instance = new AppContext("data");
        return instance;
    }

    public static synchronized AppContext initialise(String dataDirectory) {
        instance = new AppContext(dataDirectory);
        return instance;
    }

    /** Brings loan state up to date and starts the background alert sweep. */
    public void startup() {
        circulationService.refreshOverdueState();
        circulationService.expireStaleReservations("system");
        notificationService.runChecks();
        notificationService.startScheduler(5, TimeUnit.MINUTES);
    }

    public void shutdown() {
        notificationService.stopScheduler();
        AppLogger.info("Application stopped");
    }

    public DataStore store() { return store; }

    public BookRepository books() { return bookRepository; }
    public AuthorRepository authors() { return authorRepository; }
    public GenreRepository genres() { return genreRepository; }
    public MemberRepository members() { return memberRepository; }
    public LoanRepository loans() { return loanRepository; }
    public ReservationRepository reservations() { return reservationRepository; }
    public PaymentRepository payments() { return paymentRepository; }
    public NotificationRepository notifications() { return notificationRepository; }
    public AuditRepository auditEntries() { return auditRepository; }

    public AuditService audit() { return auditService; }
    public AuthService auth() { return authService; }
    public CatalogService catalog() { return catalogService; }
    public MemberService memberService() { return memberService; }
    public NotificationService notifier() { return notificationService; }
    public CirculationService circulation() { return circulationService; }
    public ReportService reports() { return reportService; }
    public ImportExportService io() { return importExportService; }
    public BackupService backups() { return backupService; }
}
