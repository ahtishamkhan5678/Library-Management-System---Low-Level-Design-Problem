package com.airtribe.library.service;

import com.airtribe.library.exception.LibraryException;
import com.airtribe.library.model.Book;
import com.airtribe.library.model.BookCopy;
import com.airtribe.library.model.Branch;
import com.airtribe.library.model.Loan;
import com.airtribe.library.model.Patron;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

/** Checkout and return. */
public class LendingService {

    private static final Logger log = LoggerFactory.getLogger(LendingService.class);

    /** Loans that are still open, by copy ID. */
    private final Map<String, Loan> activeLoans = new HashMap<>();
    private final Inventory inventory;
    private final PatronService patrons;
    private final BranchService branches;
    private final ReservationService reservations;

    public LendingService(Inventory inventory, PatronService patrons, BranchService branches,
                          ReservationService reservations) {
        this.inventory = inventory;
        this.patrons = patrons;
        this.branches = branches;
        this.reservations = reservations;
    }

    public Loan checkout(String isbn, String patronId, String branchId) {
        Book book = inventory.getBook(isbn);
        Patron patron = patrons.getPatron(patronId);
        Branch branch = branches.getBranch(branchId);
        if (patron.isBorrowing(book)) {
            throw new LibraryException(patron.getName() + " already has " + book.getTitle());
        }
        if (patron.getActiveLoans().size() >= patron.getMaxLoans()) {
            throw new LibraryException(patron.getName() + " has reached the limit of "
                    + patron.getMaxLoans() + " books");
        }
        // A copy on hold for this patron comes first, so that it does not stay on hold
        BookCopy copy = inventory.getCopies(isbn).stream()
                .filter(c -> c.getBranch() == branch && c.canBeBorrowedBy(patron))
                .min(Comparator.comparing(c -> !c.isHeldFor(patron)))
                .orElseThrow(() -> new LibraryException("No copy of " + book.getTitle()
                        + " is available at " + branch.getName()));

        copy.markBorrowed(patron);
        Loan loan = new Loan(copy, patron, LocalDate.now());
        patron.addLoan(loan);
        activeLoans.put(copy.getId(), loan);
        log.info("Checkout: copy {} to patron {}, due {}", copy.getId(), patronId, loan.getDueDate());
        return loan;
    }

    public Loan returnCopy(String copyId) {
        BookCopy copy = inventory.getCopy(copyId);
        Loan loan = activeLoans.remove(copyId);
        if (loan == null) {
            throw new LibraryException("Copy " + copyId + " is not borrowed");
        }
        loan.close(LocalDate.now());
        copy.markAvailable();
        log.info("Return: copy {} from patron {}", copyId, loan.getPatron().getId());
        reservations.assignToNextPatron(copy);
        return loan;
    }
}
