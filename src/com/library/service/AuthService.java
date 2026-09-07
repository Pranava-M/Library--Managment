package com.library.service;

import com.library.exception.AuthenticationException;
import com.library.exception.ValidationException;
import com.library.model.Member;
import com.library.model.Session;
import com.library.repository.MemberRepository;
import com.library.security.PasswordHasher;
import com.library.util.Dates;

import java.util.Optional;

/**
 * Sign-in, lockout and password management. Five consecutive failures lock an
 * account until a member of staff releases it.
 */
public class AuthService {

    public static final int MAX_ATTEMPTS = 5;

    private final MemberRepository members;
    private final AuditService audit;
    private Session current;

    public AuthService(MemberRepository members, AuditService audit) {
        this.members = members;
        this.audit = audit;
    }

    public Session login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isEmpty()) {
            throw new AuthenticationException("Please enter both an email address and a password.");
        }
        Optional<Member> found = members.findByEmail(email.trim());
        if (found.isEmpty()) {
            throw new AuthenticationException("No account exists for " + email.trim() + ".");
        }
        Member member = found.get();

        if (member.isLocked()) {
            throw new AuthenticationException("This account is locked after "
                    + MAX_ATTEMPTS + " failed attempts. Ask a librarian to unlock it.");
        }
        if (!member.isActive()) {
            throw new AuthenticationException("This account has been deactivated.");
        }
        if (!PasswordHasher.verify(password, member.getPasswordHash())) {
            member.setFailedLogins(member.getFailedLogins() + 1);
            if (member.getFailedLogins() >= MAX_ATTEMPTS) {
                member.setLocked(true);
                audit.record(member.getId(), "ACCOUNT_LOCKED", "Member", member.getId(),
                        "Locked after " + MAX_ATTEMPTS + " failed sign-in attempts");
            }
            members.save(member);
            int left = MAX_ATTEMPTS - member.getFailedLogins();
            throw new AuthenticationException(member.isLocked()
                    ? "Incorrect password. The account is now locked."
                    : "Incorrect password. " + left + " attempt" + (left == 1 ? "" : "s") + " remaining.");
        }

        member.setFailedLogins(0);
        member.setLastLogin(Dates.now());
        members.save(member);
        current = new Session(member);
        audit.record(member.getId(), "LOGIN", "Member", member.getId(), "Signed in as " + member.getRole().label());
        return current;
    }

    public void logout() {
        if (current != null) {
            audit.record(current.getMember().getId(), "LOGOUT", "Member", current.getMember().getId(), "Signed out");
        }
        current = null;
    }

    public Session current() { return current; }

    public boolean isSignedIn() { return current != null; }

    public void changePassword(Member member, String oldPassword, String newPassword) {
        if (!PasswordHasher.verify(oldPassword, member.getPasswordHash())) {
            throw new AuthenticationException("The current password is incorrect.");
        }
        setPassword(member, newPassword);
        audit.record(member.getId(), "PASSWORD_CHANGED", "Member", member.getId(), "Password updated");
    }

    public void setPassword(Member member, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new ValidationException("The password must be at least 6 characters long.");
        }
        member.setPasswordHash(PasswordHasher.hash(newPassword));
        members.save(member);
    }

    public void unlock(Member member, String actorId) {
        member.setLocked(false);
        member.setFailedLogins(0);
        members.save(member);
        audit.record(actorId, "ACCOUNT_UNLOCKED", "Member", member.getId(), "Account unlocked");
    }
}
