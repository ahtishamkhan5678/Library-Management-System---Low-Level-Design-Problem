package com.airtribe.library.model;

import com.airtribe.library.exception.LibraryException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * A library member. Each type of patron sets its own borrowing rules by overriding
 * {@link #getMaxLoans()} and {@link #getLoanDays()}.
 */
public abstract class Patron {

    private final String id;
    private String name;
    private String email;
    private final Set<Genre> preferredGenres = EnumSet.noneOf(Genre.class);
    private final List<Loan> borrowingHistory = new ArrayList<>();

    protected Patron(String id, String name, String email) {
        this.id = Validate.text(id, "Patron ID");
        update(name, email);
    }

    /** How many books this patron may have at the same time. */
    public abstract int getMaxLoans();

    /** How many days this patron may keep a book. */
    public abstract int getLoanDays();

    public final void update(String name, String email) {
        String newName = Validate.text(name, "Name");
        String newEmail = Validate.text(email, "Email");
        if (!newEmail.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new LibraryException("Invalid email: " + email);
        }
        this.name = newName;
        this.email = newEmail;
    }

    public void setPreferredGenres(Set<Genre> genres) {
        Validate.notNull(genres, "Preferred genres");
        preferredGenres.clear();
        preferredGenres.addAll(genres);
    }

    public void addLoan(Loan loan) {
        borrowingHistory.add(loan);
    }

    /** Every loan, past and current, oldest first. */
    public List<Loan> getBorrowingHistory() {
        return Collections.unmodifiableList(borrowingHistory);
    }

    public List<Loan> getActiveLoans() {
        return borrowingHistory.stream().filter(Loan::isActive).collect(Collectors.toList());
    }

    public boolean isBorrowing(Book book) {
        return getActiveLoans().stream().anyMatch(loan -> loan.getBook().equals(book));
    }

    /** The different books this patron has ever borrowed. */
    public Set<Book> getBooksRead() {
        return borrowingHistory.stream().map(Loan::getBook).collect(Collectors.toSet());
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public Set<Genre> getPreferredGenres() {
        return Collections.unmodifiableSet(preferredGenres);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Patron && id.equals(((Patron) other).id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return id + " | " + name + " | " + email + " | " + getClass().getSimpleName();
    }
}
