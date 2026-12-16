package com.airtribe.library.model;

import com.airtribe.library.exception.LibraryException;

/** Shared input checks. */
public final class Validate {

    private Validate() {
    }

    public static String text(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new LibraryException(field + " must not be blank");
        }
        return value.trim();
    }

    public static <T> T notNull(T value, String field) {
        if (value == null) {
            throw new LibraryException(field + " is required");
        }
        return value;
    }
}
