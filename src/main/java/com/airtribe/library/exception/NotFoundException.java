package com.airtribe.library.exception;

/** The requested book, patron, branch or copy does not exist. */
public class NotFoundException extends LibraryException {
    public NotFoundException(String what, String id) {
        super("No " + what + " with ID " + id);
    }
}
