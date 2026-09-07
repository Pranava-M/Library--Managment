package com.library.exception;

/** Root of the application exception hierarchy so the UI can catch one type. */
public class LibraryException extends RuntimeException {
    public LibraryException(String message) { super(message); }
    public LibraryException(String message, Throwable cause) { super(message, cause); }
}
