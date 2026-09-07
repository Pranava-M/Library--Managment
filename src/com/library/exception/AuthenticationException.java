package com.library.exception;

/** Raised for bad credentials, locked accounts or expired sessions. */
public class AuthenticationException extends LibraryException {
    public AuthenticationException(String message) { super(message); }
}
