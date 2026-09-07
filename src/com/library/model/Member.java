package com.library.model;

import com.library.util.Dates;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** A library member, which doubles as the login account for the application. */
public class Member {

    private String id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String address;
    private LocalDate dateOfBirth;
    private MemberType type = MemberType.STUDENT;
    private Role role = Role.MEMBER;
    private LocalDate registeredOn = LocalDate.now();
    private LocalDate membershipExpiry = LocalDate.now().plusYears(1);
    private boolean active = true;
    private String passwordHash;
    private int failedLogins;
    private boolean locked;
    private LocalDateTime lastLogin;
    private double outstandingFine;

    public Member() { }

    public Member(String id, String firstName, String lastName, MemberType type) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.type = type;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getFullName() {
        return ((firstName == null ? "" : firstName) + " " + (lastName == null ? "" : lastName)).trim();
    }

    public String getInitials() {
        String a = firstName == null || firstName.isEmpty() ? "?" : firstName.substring(0, 1);
        String b = lastName == null || lastName.isEmpty() ? "" : lastName.substring(0, 1);
        return (a + b).toUpperCase();
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public MemberType getType() { return type; }
    public void setType(MemberType type) { this.type = type; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public LocalDate getRegisteredOn() { return registeredOn; }
    public void setRegisteredOn(LocalDate registeredOn) { this.registeredOn = registeredOn; }

    public LocalDate getMembershipExpiry() { return membershipExpiry; }
    public void setMembershipExpiry(LocalDate membershipExpiry) { this.membershipExpiry = membershipExpiry; }

    public boolean isMembershipExpired() {
        return membershipExpiry != null && membershipExpiry.isBefore(Dates.today());
    }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public int getFailedLogins() { return failedLogins; }
    public void setFailedLogins(int failedLogins) { this.failedLogins = failedLogins; }

    public boolean isLocked() { return locked; }
    public void setLocked(boolean locked) { this.locked = locked; }

    public LocalDateTime getLastLogin() { return lastLogin; }
    public void setLastLogin(LocalDateTime lastLogin) { this.lastLogin = lastLogin; }

    public double getOutstandingFine() { return outstandingFine; }
    public void setOutstandingFine(double outstandingFine) { this.outstandingFine = Math.max(0, outstandingFine); }
    public void addFine(double amount) { setOutstandingFine(this.outstandingFine + amount); }
    public void reduceFine(double amount) { setOutstandingFine(this.outstandingFine - amount); }

    public int getMaxBooks() { return type.maxBooks(); }

    @Override public String toString() { return getFullName() + " (" + id + ")"; }
}
