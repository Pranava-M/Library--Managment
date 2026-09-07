package com.library.exception;

/** Raised when an operation is well formed but forbidden by a circulation rule. */
public class BusinessRuleException extends LibraryException {
    public BusinessRuleException(String message) { super(message); }
}
