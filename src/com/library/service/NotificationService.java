package com.library.service;

import com.library.model.*;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import com.library.repository.NotificationRepository;
import com.library.util.Dates;
import com.library.util.Money;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Builds the notification centre. A background task re-runs the checks
 * periodically so alerts appear without anyone pressing a button.
 */
public class NotificationService {

    private static final int DUE_SOON_WINDOW_DAYS = 3;

    private final NotificationRepository notifications;
    private final LoanRepository loans;
    private final MemberRepository members;
    private ScheduledExecutorService scheduler;
    private Runnable listener;

    public NotificationService(NotificationRepository notifications, LoanRepository loans, MemberRepository members) {
        this.notifications = notifications;
        this.loans = loans;
        this.members = members;
    }

    public void onChange(Runnable listener) { this.listener = listener; }

    public Notification push(String memberId, NotificationType type, String title, String message, String reference) {
        Notification n = new Notification(notifications.nextId(), memberId, type, title, message);
        n.setReference(reference == null ? "" : reference);
        notifications.save(n);
        if (listener != null) listener.run();
        return n;
    }

    /** Runs the due-soon, overdue and membership checks. Returns how many alerts were raised. */
    public int runChecks() {
        int created = 0;
        LocalDate today = Dates.today();

        for (Loan loan : loans.findDueBetween(today, today.plusDays(DUE_SOON_WINDOW_DAYS))) {
            String ref = "DUE:" + loan.getId() + ":" + loan.getDueDate();
            if (notifications.alreadySent(NotificationType.DUE_SOON, ref)) continue;
            push(loan.getMemberId(), NotificationType.DUE_SOON, "Book due " + Dates.relative(loan.getDueDate()),
                    "Loan " + loan.getId() + " is due on " + Dates.format(loan.getDueDate()) + ".", ref);
            created++;
        }

        for (Loan loan : loans.findOverdue()) {
            String ref = "OVERDUE:" + loan.getId() + ":" + today;
            if (notifications.alreadySent(NotificationType.OVERDUE, ref)) continue;
            push(loan.getMemberId(), NotificationType.OVERDUE, "Loan overdue by " + loan.getDaysOverdue() + " days",
                    "Loan " + loan.getId() + " was due on " + Dates.format(loan.getDueDate())
                            + ". Fine so far: " + Money.format(loan.getFine()) + ".", ref);
            created++;
        }

        for (Member member : members.findExpiring(30)) {
            String ref = "MEMBERSHIP:" + member.getId() + ":" + member.getMembershipExpiry();
            if (notifications.alreadySent(NotificationType.MEMBERSHIP, ref)) continue;
            push(member.getId(), NotificationType.MEMBERSHIP, "Membership expiring soon",
                    "Your membership expires on " + Dates.format(member.getMembershipExpiry()) + ".", ref);
            created++;
        }
        return created;
    }

    /** Starts the periodic sweep. The interval is deliberately short so a demo shows it working. */
    public void startScheduler(long period, TimeUnit unit) {
        stopScheduler();
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "notification-scheduler");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(() -> {
            try {
                runChecks();
            } catch (Exception e) {
                com.library.util.AppLogger.error("Notification sweep failed", e);
            }
        }, period, period, unit);
    }

    public void stopScheduler() {
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
    }

    public List<Notification> latest(int limit) { return notifications.latest(limit); }

    public List<Notification> forMember(String memberId) { return notifications.forMember(memberId); }

    public long unreadCount() { return notifications.unreadCount(); }

    public void markRead(String id) {
        notifications.findById(id).ifPresent(n -> {
            n.setRead(true);
            notifications.save(n);
        });
        if (listener != null) listener.run();
    }

    public void markAllRead() {
        List<Notification> all = notifications.findAll();
        all.forEach(n -> n.setRead(true));
        notifications.saveAll(all);
        if (listener != null) listener.run();
    }
}
