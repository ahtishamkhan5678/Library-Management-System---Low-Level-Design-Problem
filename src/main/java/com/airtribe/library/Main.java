package com.airtribe.library;

import com.airtribe.library.exception.LibraryException;
import com.airtribe.library.model.Book;
import com.airtribe.library.model.CopyStatus;
import com.airtribe.library.model.Genre;
import com.airtribe.library.model.Loan;
import com.airtribe.library.model.Patron;
import com.airtribe.library.model.PatronType;
import com.airtribe.library.notification.ConsoleNotifier;
import com.airtribe.library.recommendation.PreferenceStrategy;
import com.airtribe.library.recommendation.SimilarPatronsStrategy;
import com.airtribe.library.search.SearchByAuthor;
import com.airtribe.library.search.SearchByIsbn;
import com.airtribe.library.search.SearchByTitle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Set;

/** Runs through every feature with sample data. */
public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    private static final String EFFECTIVE_JAVA = "978-0-13-468599-1";
    private static final String JAVA_PUZZLERS = "978-0-321-33678-1";
    private static final String CLEAN_CODE = "978-0-13-235088-4";
    private static final String SAPIENS = "978-0-06-231609-7";
    private static final String COSMOS = "978-0-345-53943-4";

    public static void main(String[] args) {
        Library library = new Library();
        library.reservations().addObserver(new ConsoleNotifier());

        title("Books, branches and copies");
        library.branches().addBranch("B1", "Central");
        library.branches().addBranch("B2", "Riverside");
        library.inventory().addBook(new Book(EFFECTIVE_JAVA, "Effective Java", "Joshua Bloch", 2018, Genre.TECHNOLOGY));
        library.inventory().addBook(new Book(JAVA_PUZZLERS, "Java Puzzlers", "Joshua Bloch", 2005, Genre.TECHNOLOGY));
        library.inventory().addBook(new Book(CLEAN_CODE, "Clean Code", "Robert Martin", 2007, Genre.TECHNOLOGY));
        library.inventory().addBook(new Book(SAPIENS, "Sapiens", "Yuval Noah Harari", 2015, Genre.HISTORY));
        library.inventory().addBook(new Book(COSMOS, "Cosmos", "Carl Sagan", 2013, Genre.SCIENCE));
        library.inventory().updateBook(CLEAN_CODE, "Clean Code", "Robert C. Martin", 2008, Genre.TECHNOLOGY);
        String effectiveJavaCopy = library.addCopy(EFFECTIVE_JAVA, "B1").getId();
        library.addCopy(CLEAN_CODE, "B1");
        String sapiensCopy = library.addCopy(SAPIENS, "B1").getId();
        library.addCopy(COSMOS, "B2");

        title("Search");
        print("Title 'java'", library.inventory().search(new SearchByTitle(), "java"));
        print("Author 'sagan'", library.inventory().search(new SearchByAuthor(), "sagan"));
        print("ISBN " + SAPIENS, library.inventory().search(new SearchByIsbn(), SAPIENS));

        title("Patrons");
        Patron asha = library.patrons().addPatron(PatronType.STUDENT, "Asha", "asha@example.com");
        Patron ravi = library.patrons().addPatron(PatronType.FACULTY, "Ravi", "ravi@example.com");
        library.patrons().updatePatron(asha.getId(), "Asha Rao", "asha.rao@example.com");
        library.patrons().setPreferences(asha.getId(), Set.of(Genre.SCIENCE));
        print("Patrons", library.patrons().getPatrons());

        title("Checkout");
        Loan loan = library.lending().checkout(EFFECTIVE_JAVA, asha.getId(), "B1");
        System.out.println(asha.getName() + ": " + loan);
        library.lending().checkout(CLEAN_CODE, ravi.getId(), "B1");
        print("Borrowed copies", library.inventory().getCopiesByStatus(CopyStatus.BORROWED));
        print("Available copies", library.inventory().getCopiesByStatus(CopyStatus.AVAILABLE));
        attempt(() -> library.lending().checkout(EFFECTIVE_JAVA, ravi.getId(), "B1"));
        attempt(() -> library.inventory().removeBook(EFFECTIVE_JAVA));

        title("Reserve, return and notify");
        int position = library.reservations().reserve(EFFECTIVE_JAVA, ravi.getId());
        System.out.println(ravi.getName() + " is number " + position + " in the queue");
        library.lending().returnCopy(effectiveJavaCopy);
        library.lending().checkout(EFFECTIVE_JAVA, ravi.getId(), "B1");
        print(asha.getName() + "'s history", asha.getBorrowingHistory());

        title("Transfer between branches");
        library.branches().transfer(sapiensCopy, "B2");
        print("Copies of Sapiens", library.inventory().getCopies(SAPIENS));

        title("Recommendations for " + asha.getName());
        print("From own history and preferences",
                library.recommendations().recommend(asha.getId(), new PreferenceStrategy(), 3));
        print("From patrons with similar history", library.recommendations().recommend(asha.getId(),
                new SimilarPatronsStrategy(library.patrons().getPatrons()), 3));

        title("Remove a book");
        library.inventory().removeBook(JAVA_PUZZLERS);
        print("Title 'puzzlers'", library.inventory().search(new SearchByTitle(), "puzzlers"));
    }

    /** Runs a request that is expected to be refused, and logs the reason. */
    private static void attempt(Runnable request) {
        try {
            request.run();
        } catch (LibraryException e) {
            log.warn("Refused: {}", e.getMessage());
        }
    }

    private static void title(String text) {
        System.out.println("\n== " + text + " ==");
    }

    private static void print(String label, Collection<?> items) {
        System.out.println(label + ":");
        if (items.isEmpty()) {
            System.out.println("  (none)");
        }
        items.forEach(item -> System.out.println("  " + item));
    }
}
