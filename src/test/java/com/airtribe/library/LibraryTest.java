package com.airtribe.library;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.airtribe.library.exception.LibraryException;
import com.airtribe.library.exception.NotFoundException;
import com.airtribe.library.model.Book;
import com.airtribe.library.model.CopyStatus;
import com.airtribe.library.model.Genre;
import com.airtribe.library.model.Loan;
import com.airtribe.library.model.Patron;
import com.airtribe.library.model.PatronType;
import com.airtribe.library.recommendation.PreferenceStrategy;
import com.airtribe.library.recommendation.SimilarPatronsStrategy;
import com.airtribe.library.search.SearchByAuthor;
import com.airtribe.library.search.SearchByIsbn;
import com.airtribe.library.search.SearchByTitle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LibraryTest {

    private static final String JAVA = "9780134685991";
    private static final String CODE = "9780132350884";
    private static final String COSMOS = "9780345539434";
    private static final String SAPIENS = "9780062316097";

    private Library library;
    private Patron student;
    private Patron teacher;
    private String javaCopy;
    private final List<String> messages = new ArrayList<>();

    @BeforeEach
    void setUp() {
        library = new Library();
        library.branches().addBranch("B1", "Central");
        library.branches().addBranch("B2", "Riverside");
        library.inventory().addBook(new Book("978-0-13-468599-1", "Effective Java", "Joshua Bloch", 2018, Genre.TECHNOLOGY));
        library.inventory().addBook(new Book(CODE, "Clean Code", "Robert Martin", 2008, Genre.TECHNOLOGY));
        library.inventory().addBook(new Book(COSMOS, "Cosmos", "Carl Sagan", 2013, Genre.SCIENCE));
        library.inventory().addBook(new Book(SAPIENS, "Sapiens", "Yuval Noah Harari", 2015, Genre.HISTORY));
        javaCopy = library.addCopy(JAVA, "B1").getId();
        student = library.patrons().addPatron(PatronType.STUDENT, "Asha", "asha@example.com");
        teacher = library.patrons().addPatron(PatronType.FACULTY, "Ravi", "ravi@example.com");
        library.reservations().addObserver((patron, copy) -> messages.add(patron.getId() + ":" + copy.getId()));
    }

    private void refused(Runnable action) {
        assertThrows(LibraryException.class, action::run);
    }

    private CopyStatus status(String copyId) {
        return library.inventory().getCopy(copyId).getStatus();
    }

    // Books

    @Test
    void searchesByTitleAuthorAndIsbn() {
        assertEquals(1, library.inventory().search(new SearchByTitle(), "JAVA").size());
        assertEquals("Cosmos", library.inventory().search(new SearchByAuthor(), "sagan").get(0).getTitle());
        assertEquals(1, library.inventory().search(new SearchByIsbn(), "978-0-13-235088-4").size());
        assertTrue(library.inventory().search(new SearchByTitle(), "missing").isEmpty());
        refused(() -> library.inventory().search(new SearchByTitle(), " "));
    }

    @Test
    void updatesABook() {
        library.inventory().updateBook(CODE, "Clean Code 2", "Uncle Bob", 2020, Genre.TECHNOLOGY);
        Book book = library.inventory().getBook(CODE);
        assertEquals("Clean Code 2", book.getTitle());
        assertEquals("Uncle Bob", book.getAuthor());
        assertEquals(2020, book.getPublicationYear());
    }

    @Test
    void aBadUpdateChangesNothing() {
        refused(() -> library.inventory().updateBook(CODE, "New title", "New author", 9999, Genre.FICTION));
        assertEquals("Clean Code", library.inventory().getBook(CODE).getTitle());
    }

    @Test
    void rejectsDuplicateAndInvalidBooks() {
        refused(() -> library.inventory().addBook(new Book(JAVA, "Other", "Other", 2000, Genre.FICTION)));
        refused(() -> new Book("123", "T", "A", 2000, Genre.FICTION));
        refused(() -> new Book(JAVA, " ", "A", 2000, Genre.FICTION));
    }

    @Test
    void removesABookAndItsCopiesButNotWhileBorrowed() {
        library.lending().checkout(JAVA, student.getId(), "B1");
        refused(() -> library.inventory().removeBook(JAVA));
        library.lending().returnCopy(javaCopy);
        library.inventory().removeBook(JAVA);
        assertThrows(NotFoundException.class, () -> library.inventory().getBook(JAVA));
        assertThrows(NotFoundException.class, () -> library.inventory().getCopy(javaCopy));
    }

    // Patrons

    @Test
    void updatesAPatronAndRejectsABadEmail() {
        library.patrons().updatePatron(student.getId(), "Asha Rao", "new@example.com");
        assertEquals("Asha Rao", student.getName());
        refused(() -> library.patrons().updatePatron(student.getId(), "X", "not-an-email"));
        assertEquals("Asha Rao", student.getName());
    }

    @Test
    void rejectedPatronDoesNotUseUpAnId() {
        refused(() -> library.patrons().addPatron(PatronType.STUDENT, "", "a@b.com"));
        assertEquals("P3", library.patrons().addPatron(PatronType.STUDENT, "Meena", "m@b.com").getId());
    }

    @Test
    void missingValuesAreRefusedAndChangeNothing() {
        library.patrons().setPreferences(student.getId(), Set.of(Genre.SCIENCE));
        refused(() -> library.patrons().setPreferences(student.getId(), null));
        assertEquals(Set.of(Genre.SCIENCE), student.getPreferredGenres());
        refused(() -> library.patrons().addPatron(null, "Meena", "m@example.com"));
        refused(() -> library.inventory().addBook(null));
        refused(() -> library.recommendations().recommend(student.getId(), new PreferenceStrategy(), 0));
    }

    // Lending

    @Test
    void checkoutAndReturnUpdateInventoryAndHistory() {
        Loan loan = library.lending().checkout(JAVA, student.getId(), "B1");
        assertEquals(CopyStatus.BORROWED, status(javaCopy));
        assertEquals(1, library.inventory().getCopiesByStatus(CopyStatus.BORROWED).size());
        assertEquals(1, student.getActiveLoans().size());

        library.lending().returnCopy(javaCopy);
        assertEquals(CopyStatus.AVAILABLE, status(javaCopy));
        assertFalse(loan.isActive());
        assertTrue(student.getActiveLoans().isEmpty());
        assertEquals(List.of(loan), student.getBorrowingHistory());
        refused(() -> library.lending().returnCopy(javaCopy));
    }

    @Test
    void patronTypesHaveDifferentRules() {
        library.addCopy(JAVA, "B1");
        LocalDate before = LocalDate.now();
        LocalDate studentDue = library.lending().checkout(JAVA, student.getId(), "B1").getDueDate();
        LocalDate teacherDue = library.lending().checkout(JAVA, teacher.getId(), "B1").getDueDate();
        assertFalse(studentDue.isBefore(before.plusDays(14)));
        assertTrue(teacherDue.isAfter(studentDue));
    }

    @Test
    void studentCannotBorrowAFourthBook() {
        for (String isbn : List.of(CODE, COSMOS, SAPIENS)) {
            library.addCopy(isbn, "B1");
            library.lending().checkout(isbn, student.getId(), "B1");
        }
        refused(() -> library.lending().checkout(JAVA, student.getId(), "B1"));
        assertEquals(CopyStatus.AVAILABLE, status(javaCopy));
    }

    @Test
    void refusesUnavailableWrongBranchAndSameBookTwice() {
        refused(() -> library.lending().checkout(JAVA, student.getId(), "B2"));
        library.lending().checkout(JAVA, student.getId(), "B1");
        refused(() -> library.lending().checkout(JAVA, teacher.getId(), "B1"));
        library.addCopy(JAVA, "B1");
        refused(() -> library.lending().checkout(JAVA, student.getId(), "B1"));
    }

    @Test
    void refusedRequestsAreLoggedOnceWithoutNames() {
        Logger logger = (Logger) LoggerFactory.getLogger("com.airtribe.library");
        ListAppender<ILoggingEvent> logged = new ListAppender<>();
        logged.start();
        logger.addAppender(logged);
        try {
            library.lending().checkout(JAVA, student.getId(), "B1");
            logged.list.clear();
            refused(() -> library.lending().checkout(JAVA, student.getId(), "B1"));
            refused(() -> library.patrons().getPatron("P99"));
            refused(() -> library.branches().transfer(javaCopy, "B2"));
        } finally {
            logger.detachAppender(logged);
        }
        assertEquals(3, logged.list.size());
        assertTrue(logged.list.stream().allMatch(event -> event.getLevel() == Level.WARN));
        assertEquals("Refused: Patron P1 already has Effective Java", logged.list.get(0).getFormattedMessage());
    }

    // Branches

    @Test
    void transfersOnlyAvailableCopies() {
        library.branches().transfer(javaCopy, "B2");
        assertEquals("Riverside", library.inventory().getCopy(javaCopy).getBranch().getName());
        refused(() -> library.branches().transfer(javaCopy, "B2"));
        library.lending().checkout(JAVA, student.getId(), "B2");
        refused(() -> library.branches().transfer(javaCopy, "B1"));
    }

    // Reservations

    @Test
    void returnedBookIsHeldForTheFirstInTheQueue() {
        Patron third = library.patrons().addPatron(PatronType.STUDENT, "Meena", "m@example.com");
        library.lending().checkout(JAVA, student.getId(), "B1");
        assertEquals(1, library.reservations().reserve(JAVA, teacher.getId()));
        assertEquals(2, library.reservations().reserve(JAVA, third.getId()));

        library.lending().returnCopy(javaCopy);
        assertEquals(List.of(teacher.getId() + ":" + javaCopy), messages);
        assertEquals(CopyStatus.ON_HOLD, status(javaCopy));
        refused(() -> library.lending().checkout(JAVA, third.getId(), "B1"));

        library.lending().checkout(JAVA, teacher.getId(), "B1");
        library.lending().returnCopy(javaCopy);
        assertEquals(third.getId() + ":" + javaCopy, messages.get(1));
    }

    @Test
    void cancellingAHoldPassesTheBookOn() {
        Patron third = library.patrons().addPatron(PatronType.STUDENT, "Meena", "m@example.com");
        library.lending().checkout(JAVA, student.getId(), "B1");
        library.reservations().reserve(JAVA, teacher.getId());
        library.reservations().reserve(JAVA, third.getId());
        library.lending().returnCopy(javaCopy);

        library.reservations().cancel(JAVA, teacher.getId());
        assertEquals(third.getId() + ":" + javaCopy, messages.get(1));
        library.reservations().cancel(JAVA, third.getId());
        assertEquals(CopyStatus.AVAILABLE, status(javaCopy));
        refused(() -> library.reservations().cancel(JAVA, third.getId()));
    }

    @Test
    void refusesUnnecessaryReservations() {
        refused(() -> library.reservations().reserve(JAVA, teacher.getId())); // a copy is free
        refused(() -> library.reservations().reserve(CODE, teacher.getId())); // the library has no copy
        library.lending().checkout(JAVA, student.getId(), "B1");
        refused(() -> library.reservations().reserve(JAVA, student.getId())); // already has it
        library.reservations().reserve(JAVA, teacher.getId());
        refused(() -> library.reservations().reserve(JAVA, teacher.getId())); // already in the queue
    }

    @Test
    void aNewCopyGoesToTheQueueFirst() {
        library.lending().checkout(JAVA, student.getId(), "B1");
        library.reservations().reserve(JAVA, teacher.getId());
        String newCopy = library.addCopy(JAVA, "B2").getId();
        assertEquals(CopyStatus.ON_HOLD, status(newCopy));
        assertEquals(1, messages.size());
    }

    @Test
    void aBrokenNotifierDoesNotStopTheReturn() {
        Library other = new Library();
        other.branches().addBranch("B1", "Central");
        other.inventory().addBook(new Book(JAVA, "Effective Java", "Joshua Bloch", 2018, Genre.TECHNOLOGY));
        String copy = other.addCopy(JAVA, "B1").getId();
        other.patrons().addPatron(PatronType.STUDENT, "A", "a@b.com");
        other.patrons().addPatron(PatronType.STUDENT, "B", "b@b.com");
        other.reservations().addObserver((patron, c) -> {
            throw new IllegalStateException("test: mail server down");
        });
        other.reservations().addObserver((patron, c) -> messages.add("sent"));
        other.lending().checkout(JAVA, "P1", "B1");
        other.reservations().reserve(JAVA, "P2");
        other.lending().returnCopy(copy);
        assertEquals(List.of("sent"), messages);
    }

    // Recommendations

    @Test
    void recommendsFromPreferencesAndHistory() {
        library.lending().checkout(JAVA, student.getId(), "B1");
        library.patrons().setPreferences(student.getId(), Set.of(Genre.SCIENCE));
        List<Book> books = library.recommendations().recommend(student.getId(), new PreferenceStrategy(), 5);
        // Cosmos: preferred genre (3). Clean Code: same genre as a book read (1). Sapiens: no match.
        assertEquals(List.of("Cosmos", "Clean Code"), books.stream().map(Book::getTitle).toList());
        assertEquals(1, library.recommendations().recommend(student.getId(), new PreferenceStrategy(), 1).size());
    }

    @Test
    void recommendsWhatSimilarPatronsRead() {
        library.addCopy(JAVA, "B1");
        library.addCopy(SAPIENS, "B1");
        library.lending().checkout(JAVA, student.getId(), "B1");
        library.lending().checkout(JAVA, teacher.getId(), "B1");
        library.lending().checkout(SAPIENS, teacher.getId(), "B1");
        var strategy = new SimilarPatronsStrategy(library.patrons().getPatrons());
        List<Book> books = library.recommendations().recommend(student.getId(), strategy, 5);
        assertEquals(List.of("Sapiens"), books.stream().map(Book::getTitle).toList());
    }
}
