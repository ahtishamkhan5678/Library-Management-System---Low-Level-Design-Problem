package com.airtribe.library;

import com.airtribe.library.factory.PatronFactory;
import com.airtribe.library.model.BookCopy;
import com.airtribe.library.service.BranchService;
import com.airtribe.library.service.Inventory;
import com.airtribe.library.service.LendingService;
import com.airtribe.library.service.PatronService;
import com.airtribe.library.service.RecommendationService;
import com.airtribe.library.service.ReservationService;

/** Creates the services and connects them to each other. */
public class Library {

    private final Inventory inventory = new Inventory();
    private final PatronService patrons = new PatronService(new PatronFactory());
    private final BranchService branches = new BranchService(inventory);
    private final ReservationService reservations = new ReservationService(inventory, patrons);
    private final LendingService lending = new LendingService(inventory, patrons, branches, reservations);
    private final RecommendationService recommendations = new RecommendationService(inventory, patrons);

    /** Adds a copy to a branch. If patrons are waiting for the book, the first one gets it. */
    public BookCopy addCopy(String isbn, String branchId) {
        return reservations.addCopy(isbn, branches.getBranch(branchId));
    }

    public Inventory inventory() {
        return inventory;
    }

    public PatronService patrons() {
        return patrons;
    }

    public BranchService branches() {
        return branches;
    }

    public ReservationService reservations() {
        return reservations;
    }

    public LendingService lending() {
        return lending;
    }

    public RecommendationService recommendations() {
        return recommendations;
    }
}
