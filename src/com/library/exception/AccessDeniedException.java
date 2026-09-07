package com.library.exception;

/** Raised when the signed in role lacks the permission required by an action. */
public class AccessDeniedException extends LibraryException {
    public AccessDeniedException(String permission) {
        super("Your role does not have permission to " + permission + ".");
    }
}
