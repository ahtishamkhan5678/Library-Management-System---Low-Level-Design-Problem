package com.airtribe.library.model;

import com.airtribe.library.exception.LibraryException;

/** One physical copy of a book. It controls its own status, so it can never be in an invalid state. */
public class BookCopy {

    private final String id;
    private final Book book;
    private Branch branch;
    private CopyStatus status = CopyStatus.AVAILABLE;
    private Patron heldFor;

    public BookCopy(String id, Book book, Branch branch) {
        this.id = Validate.text(id, "Copy ID");
        this.book = Validate.notNull(book, "Book");
        this.branch = Validate.notNull(branch, "Branch");
    }

    public boolean canBeBorrowedBy(Patron patron) {
        return status == CopyStatus.AVAILABLE || isHeldFor(patron);
    }

    public boolean isHeldFor(Patron patron) {
        return status == CopyStatus.ON_HOLD && heldFor.equals(patron);
    }

    public void markBorrowed(Patron patron) {
        if (!canBeBorrowedBy(patron)) {
            throw new LibraryException("Copy " + id + " is " + status);
        }
        status = CopyStatus.BORROWED;
        heldFor = null;
    }

    public void markAvailable() {
        status = CopyStatus.AVAILABLE;
        heldFor = null;
    }

    public void holdFor(Patron patron) {
        if (status != CopyStatus.AVAILABLE) {
            throw new LibraryException("Copy " + id + " is " + status);
        }
        heldFor = Validate.notNull(patron, "Patron");
        status = CopyStatus.ON_HOLD;
    }

    public void moveTo(Branch destination) {
        if (status != CopyStatus.AVAILABLE) {
            throw new LibraryException("Copy " + id + " cannot be moved, it is " + status);
        }
        branch = Validate.notNull(destination, "Branch");
    }

    public String getId() {
        return id;
    }

    public Book getBook() {
        return book;
    }

    public Branch getBranch() {
        return branch;
    }

    public CopyStatus getStatus() {
        return status;
    }

    @Override
    public String toString() {
        return id + " | " + book.getTitle() + " | " + branch.getName() + " | " + status;
    }
}
