package com.library.exception;

/** Raised when user supplied input fails a format or presence rule. */
public class ValidationException extends LibraryException {
    public ValidationException(String message) { super(message); }
}
