package com.airtribe.library.service;

import com.airtribe.library.exception.LibraryException;
import com.airtribe.library.exception.NotFoundException;
import org.slf4j.Logger;

/**
 * Logs a refused request and creates the exception for it, so no service can forget to log one.
 * Messages use patron IDs, never names or emails.
 */
final class Refusal {

    private Refusal() {
    }

    static LibraryException because(Logger log, String reason) {
        log.warn("Refused: {}", reason);
        return new LibraryException(reason);
    }

    static NotFoundException notFound(Logger log, String what, String id) {
        NotFoundException e = new NotFoundException(what, id);
        log.warn("Refused: {}", e.getMessage());
        return e;
    }
}
