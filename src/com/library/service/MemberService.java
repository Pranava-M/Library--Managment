package com.library.service;

import com.library.exception.BusinessRuleException;
import com.library.exception.NotFoundException;
import com.library.model.Member;
import com.library.model.MemberType;
import com.library.model.Role;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import com.library.security.PasswordHasher;
import com.library.util.Dates;
import com.library.util.Validators;

import java.util.Comparator;
import java.util.List;

/** Registration and maintenance of member accounts. */
public class MemberService {

    private final MemberRepository members;
    private final LoanRepository loans;
    private final AuditService audit;

    public MemberService(MemberRepository members, LoanRepository loans, AuditService audit) {
        this.members = members;
        this.loans = loans;
        this.audit = audit;
    }

    public List<Member> allMembers() {
        return members.findSorted(m -> true, Comparator.comparing(Member::getFullName, String.CASE_INSENSITIVE_ORDER));
    }

    public Member getMember(String id) {
        return members.findById(id).orElseThrow(() -> new NotFoundException("Member", id));
    }

    public Member register(Member member, String password, String actorId) {
        Validators.requireText(member.getFirstName(), "First name");
        Validators.requireText(member.getLastName(), "Last name");
        member.setEmail(Validators.requireEmail(member.getEmail()));
        if (member.getPhone() != null && !member.getPhone().isBlank()) {
            member.setPhone(Validators.requirePhone(member.getPhone()));
        }
        if (members.findByEmail(member.getEmail()).isPresent()) {
            throw new BusinessRuleException("An account already uses " + member.getEmail() + ".");
        }
        if (member.getId() == null || member.getId().isBlank()) member.setId(members.nextId());
        if (member.getRegisteredOn() == null) member.setRegisteredOn(Dates.today());
        if (member.getMembershipExpiry() == null) member.setMembershipExpiry(Dates.today().plusYears(1));
        member.setPasswordHash(PasswordHasher.hash(password == null || password.isBlank() ? "welcome123" : password));
        members.save(member);
        audit.record(actorId, "CREATE", "Member", member.getId(),
                "Registered " + member.getFullName() + " as " + member.getType().label());
        return member;
    }

    public Member update(Member member, String actorId) {
        getMember(member.getId());
        member.setEmail(Validators.requireEmail(member.getEmail()));
        members.findByEmail(member.getEmail())
                .filter(other -> !other.getId().equals(member.getId()))
                .ifPresent(other -> { throw new BusinessRuleException(member.getEmail() + " belongs to another member."); });
        members.save(member);
        audit.record(actorId, "UPDATE", "Member", member.getId(), "Updated " + member.getFullName());
        return member;
    }

    public void deactivate(String memberId, String actorId) {
        Member member = getMember(memberId);
        long open = loans.findOpenByMember(memberId).size();
        if (open > 0) {
            throw new BusinessRuleException(member.getFullName() + " still has " + open
                    + " book(s) on loan and cannot be deactivated.");
        }
        if (member.getOutstandingFine() > 0) {
            throw new BusinessRuleException(member.getFullName() + " has unpaid fines.");
        }
        member.setActive(false);
        members.save(member);
        audit.record(actorId, "DEACTIVATE", "Member", memberId, "Account deactivated");
    }

    public void activate(String memberId, String actorId) {
        Member member = getMember(memberId);
        member.setActive(true);
        members.save(member);
        audit.record(actorId, "ACTIVATE", "Member", memberId, "Account reactivated");
    }

    public void renewMembership(String memberId, int months, String actorId) {
        Member member = getMember(memberId);
        var base = member.isMembershipExpired() || member.getMembershipExpiry() == null
                ? Dates.today() : member.getMembershipExpiry();
        member.setMembershipExpiry(base.plusMonths(months));
        members.save(member);
        audit.record(actorId, "RENEW_MEMBERSHIP", "Member", memberId,
                "Extended to " + Dates.format(member.getMembershipExpiry()));
    }

    public void changeType(String memberId, MemberType type, String actorId) {
        Member member = getMember(memberId);
        member.setType(type);
        members.save(member);
        audit.record(actorId, "UPDATE", "Member", memberId, "Category changed to " + type.label());
    }

    public void changeRole(String memberId, Role role, String actorId) {
        Member member = getMember(memberId);
        member.setRole(role);
        members.save(member);
        audit.record(actorId, "UPDATE", "Member", memberId, "Role changed to " + role.label());
    }

    /** Books currently held versus the ceiling for the member's category. */
    public String borrowingSummary(Member member) {
        return loans.findOpenByMember(member.getId()).size() + " / " + member.getMaxBooks();
    }
}
