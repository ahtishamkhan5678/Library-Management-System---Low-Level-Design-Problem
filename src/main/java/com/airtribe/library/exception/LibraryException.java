package com.airtribe.library.exception;

/** A request that breaks a library rule, such as borrowing past the limit. */
public class LibraryException extends RuntimeException {
    public LibraryException(String message) {
        super(message);
    }
}
