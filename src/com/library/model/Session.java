package com.library.model;

import java.time.LocalDateTime;

/** The signed in user for the lifetime of the running application. */
public class Session {

    private final Member member;
    private final LocalDateTime startedAt = LocalDateTime.now();

    public Session(Member member) { this.member = member; }

    public Member getMember() { return member; }

    public Role getRole() { return member.getRole(); }

    public LocalDateTime getStartedAt() { return startedAt; }

    public boolean can(Permission permission) { return member.getRole().can(permission); }
}
