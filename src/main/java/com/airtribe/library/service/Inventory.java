package com.airtribe.library.service;

import com.airtribe.library.exception.LibraryException;
import com.airtribe.library.exception.NotFoundException;
import com.airtribe.library.model.Book;
import com.airtribe.library.model.BookCopy;
import com.airtribe.library.model.Branch;
import com.airtribe.library.model.CopyStatus;
import com.airtribe.library.model.Genre;
import com.airtribe.library.model.Validate;
import com.airtribe.library.search.SearchStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** The catalogue of books, and every physical copy of them. */
public class Inventory {

    private static final Logger log = LoggerFactory.getLogger(Inventory.class);

    private final Map<String, Book> books = new LinkedHashMap<>();
    private final Map<String, BookCopy> copies = new LinkedHashMap<>();
    private int nextCopyId = 1;

    public void addBook(Book book) {
        Validate.notNull(book, "Book");
        if (books.putIfAbsent(book.getIsbn(), book) != null) {
            throw new LibraryException("ISBN " + book.getIsbn() + " is already in the catalogue");
        }
        log.info("Book added: {}", book);
    }

    public Book updateBook(String isbn, String title, String author, int year, Genre genre) {
        Book book = getBook(isbn);
        book.update(title, author, year, genre);
        log.info("Book updated: {}", book);
        return book;
    }

    /** Removes a book and its copies. Refused while any copy is borrowed or on hold. */
    public void removeBook(String isbn) {
        Book book = getBook(isbn);
        if (getCopies(isbn).stream().anyMatch(copy -> copy.getStatus() != CopyStatus.AVAILABLE)) {
            throw new LibraryException("Cannot remove " + book.getTitle() + ": a copy is borrowed or on hold");
        }
        copies.values().removeIf(copy -> copy.getBook().equals(book));
        books.remove(book.getIsbn());
        log.info("Book removed: {}", book);
    }

    /** Not public: copies are added through {@link ReservationService#addCopy}, so nobody skips the queue. */
    BookCopy addCopy(String isbn, Branch branch) {
        BookCopy copy = new BookCopy("C" + nextCopyId, getBook(isbn), branch);
        nextCopyId++;
        copies.put(copy.getId(), copy);
        log.info("Copy added: {}", copy);
        return copy;
    }

    public List<Book> search(SearchStrategy strategy, String query) {
        if (query == null || query.isBlank()) {
            throw new LibraryException("Search text must not be blank");
        }
        return books.values().stream().filter(book -> strategy.matches(book, query)).collect(Collectors.toList());
    }

    public Book getBook(String isbn) {
        Book book = books.get(Book.normalizeIsbn(isbn));
        if (book == null) {
            throw new NotFoundException("book", isbn);
        }
        return book;
    }

    public BookCopy getCopy(String copyId) {
        BookCopy copy = copies.get(copyId);
        if (copy == null) {
            throw new NotFoundException("copy", copyId);
        }
        return copy;
    }

    public Collection<Book> getBooks() {
        return Collections.unmodifiableCollection(books.values());
    }

    public List<BookCopy> getCopies(String isbn) {
        Book book = getBook(isbn);
        return copies.values().stream().filter(copy -> copy.getBook().equals(book)).collect(Collectors.toList());
    }

    public List<BookCopy> getCopiesByStatus(CopyStatus status) {
        return copies.values().stream().filter(copy -> copy.getStatus() == status)
                .collect(Collectors.toCollection(ArrayList::new));
    }
}
