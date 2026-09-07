package com.library.exception;

/** Raised when a record referenced by identifier does not exist. */
public class NotFoundException extends LibraryException {
    public NotFoundException(String entity, String id) {
        super(entity + " \"" + id + "\" was not found.");
    }
    public NotFoundException(String message) { super(message); }
}
