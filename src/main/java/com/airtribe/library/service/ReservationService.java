package com.airtribe.library.service;

import com.airtribe.library.exception.LibraryException;
import com.airtribe.library.model.Book;
import com.airtribe.library.model.BookCopy;
import com.airtribe.library.model.Branch;
import com.airtribe.library.model.CopyStatus;
import com.airtribe.library.model.Patron;
import com.airtribe.library.notification.ReservationObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Keeps a first-come, first-served queue of patrons for each book. */
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);

    private final Map<Book, Deque<Patron>> queues = new HashMap<>();
    private final List<ReservationObserver> observers = new ArrayList<>();
    private final Inventory inventory;
    private final PatronService patrons;

    public ReservationService(Inventory inventory, PatronService patrons) {
        this.inventory = inventory;
        this.patrons = patrons;
    }

    public void addObserver(ReservationObserver observer) {
        observers.add(observer);
    }

    /** Adds a copy to a branch. If patrons are waiting for the book, the first one gets it. */
    public BookCopy addCopy(String isbn, Branch branch) {
        BookCopy copy = inventory.addCopy(isbn, branch);
        assignToNextPatron(copy);
        return copy;
    }

    /** Joins the queue for a book that has no free copy. Returns the position, starting from 1. */
    public int reserve(String isbn, String patronId) {
        Book book = inventory.getBook(isbn);
        Patron patron = patrons.getPatron(patronId);
        List<BookCopy> copies = inventory.getCopies(isbn);
        if (copies.isEmpty()) {
            throw new LibraryException("The library has no copies of " + book.getTitle());
        }
        if (copies.stream().anyMatch(copy -> copy.canBeBorrowedBy(patron))) {
            throw new LibraryException(book.getTitle() + " can be borrowed now, so no reservation is needed");
        }
        if (patron.isBorrowing(book)) {
            throw new LibraryException(patron.getName() + " already has " + book.getTitle());
        }
        Deque<Patron> queue = queues.computeIfAbsent(book, key -> new ArrayDeque<>());
        if (queue.contains(patron)) {
            throw new LibraryException(patron.getName() + " has already reserved " + book.getTitle());
        }
        queue.addLast(patron);
        log.info("Reservation: patron {} for ISBN {}, position {}", patronId, book.getIsbn(), queue.size());
        return queue.size();
    }

    /** Leaves the queue, or gives up a copy that is on hold. */
    public void cancel(String isbn, String patronId) {
        Book book = inventory.getBook(isbn);
        Patron patron = patrons.getPatron(patronId);
        Deque<Patron> queue = queues.get(book);
        if (queue != null && queue.remove(patron)) {
            log.info("Reservation cancelled: patron {} for ISBN {}", patronId, book.getIsbn());
            return;
        }
        BookCopy held = inventory.getCopies(isbn).stream().filter(copy -> copy.isHeldFor(patron)).findFirst()
                .orElseThrow(() -> new LibraryException(patron.getName() + " has not reserved " + book.getTitle()));
        held.markAvailable();
        log.info("Hold given up: patron {}, copy {}", patronId, held.getId());
        assignToNextPatron(held);
    }

    /** Call this when a copy becomes free. It is held for the next patron in the queue, if there is one. */
    void assignToNextPatron(BookCopy copy) {
        Deque<Patron> queue = queues.get(copy.getBook());
        if (copy.getStatus() != CopyStatus.AVAILABLE || queue == null || queue.isEmpty()) {
            return;
        }
        Patron next = queue.removeFirst();
        copy.holdFor(next);
        log.info("Copy {} is on hold for patron {}", copy.getId(), next.getId());
        for (ReservationObserver observer : observers) {
            try {
                observer.onBookReady(next, copy);
            } catch (RuntimeException e) { // one broken notifier must not stop the return
                log.error("Notifier {} failed", observer.getClass().getSimpleName(), e);
            }
        }
    }
}
