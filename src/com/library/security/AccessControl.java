package com.library.security;

import com.library.exception.AccessDeniedException;
import com.library.model.Permission;
import com.library.model.Session;

/** Single choke point for role checks so no service can forget one. */
public final class AccessControl {

    private AccessControl() { }

    public static void require(Session session, Permission permission) {
        if (session == null || !session.can(permission)) {
            throw new AccessDeniedException(permission.description());
        }
    }

    public static boolean allows(Session session, Permission permission) {
        return session != null && session.can(permission);
    }
}
