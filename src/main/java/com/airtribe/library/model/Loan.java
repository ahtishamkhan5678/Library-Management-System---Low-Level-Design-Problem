package com.airtribe.library.model;

import com.airtribe.library.exception.LibraryException;

import java.time.LocalDate;

/** One borrowing: who took which copy, and when. It stays in the patron's history after the return. */
public class Loan {

    private final BookCopy copy;
    private final Patron patron;
    private final LocalDate checkoutDate;
    private final LocalDate dueDate;
    private LocalDate returnDate;

    public Loan(BookCopy copy, Patron patron, LocalDate checkoutDate) {
        this.copy = copy;
        this.patron = patron;
        this.checkoutDate = checkoutDate;
        this.dueDate = checkoutDate.plusDays(patron.getLoanDays());
    }

    public void close(LocalDate date) {
        if (!isActive()) {
            throw new LibraryException("This loan is already closed");
        }
        returnDate = date;
    }

    public boolean isActive() {
        return returnDate == null;
    }

    public BookCopy getCopy() {
        return copy;
    }

    public Book getBook() {
        return copy.getBook();
    }

    public Patron getPatron() {
        return patron;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    @Override
    public String toString() {
        return getBook().getTitle() + " | borrowed " + checkoutDate
                + (isActive() ? " | due " + dueDate : " | returned " + returnDate);
    }
}
