package com.library.repository;

import com.library.model.Member;
import com.library.model.MemberType;
import com.library.model.Role;

import java.util.List;
import java.util.Optional;

public class MemberRepository extends Repository<Member> {

    private static final String[] COLUMNS = {
            "id", "firstName", "lastName", "email", "phone", "address", "dateOfBirth",
            "type", "role", "registeredOn", "membershipExpiry", "active", "passwordHash",
            "failedLogins", "locked", "lastLogin", "outstandingFine"
    };

    public MemberRepository(DataStore store) { super(store, "members"); }

    @Override protected String[] columns() { return COLUMNS; }

    @Override protected String idPrefix() { return "MB"; }

    @Override protected String idOf(Member m) { return m.getId(); }

    @Override protected Row toRow(Member m) {
        return new Row()
                .put("id", m.getId())
                .put("firstName", m.getFirstName())
                .put("lastName", m.getLastName())
                .put("email", m.getEmail())
                .put("phone", m.getPhone())
                .put("address", m.getAddress())
                .put("dateOfBirth", m.getDateOfBirth())
                .put("type", m.getType())
                .put("role", m.getRole())
                .put("registeredOn", m.getRegisteredOn())
                .put("membershipExpiry", m.getMembershipExpiry())
                .put("active", m.isActive())
                .put("passwordHash", m.getPasswordHash())
                .put("failedLogins", m.getFailedLogins())
                .put("locked", m.isLocked())
                .put("lastLogin", m.getLastLogin())
                .put("outstandingFine", m.getOutstandingFine());
    }

    @Override protected Member fromRow(Row r) {
        Member m = new Member();
        m.setId(r.str("id"));
        m.setFirstName(r.str("firstName"));
        m.setLastName(r.str("lastName"));
        m.setEmail(r.str("email"));
        m.setPhone(r.str("phone"));
        m.setAddress(r.str("address"));
        m.setDateOfBirth(r.date("dateOfBirth"));
        m.setType(MemberType.of(r.str("type")));
        m.setRole(Role.of(r.str("role")));
        if (r.date("registeredOn") != null) m.setRegisteredOn(r.date("registeredOn"));
        m.setMembershipExpiry(r.date("membershipExpiry"));
        m.setActive(r.b("active"));
        m.setPasswordHash(r.str("passwordHash"));
        m.setFailedLogins(r.i("failedLogins"));
        m.setLocked(r.b("locked"));
        m.setLastLogin(r.dateTime("lastLogin"));
        m.setOutstandingFine(r.d("outstandingFine"));
        return m;
    }

    public Optional<Member> findByEmail(String email) {
        if (email == null) return Optional.empty();
        return findFirst(m -> email.equalsIgnoreCase(m.getEmail()));
    }

    public List<Member> findActive() { return findWhere(Member::isActive); }

    public List<Member> findWithFines() { return findWhere(m -> m.getOutstandingFine() > 0); }

    public List<Member> findExpiring(int withinDays) {
        return findWhere(m -> m.getMembershipExpiry() != null
                && !m.isMembershipExpired()
                && com.library.util.Dates.daysBetween(com.library.util.Dates.today(), m.getMembershipExpiry()) <= withinDays);
    }
}
