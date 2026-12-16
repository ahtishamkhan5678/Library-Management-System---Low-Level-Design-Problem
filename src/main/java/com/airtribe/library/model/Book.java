package com.airtribe.library.model;

import com.airtribe.library.exception.LibraryException;

import java.time.Year;

/**
 * A title in the catalogue. The physical items on the shelves are {@link BookCopy} objects.
 * The ISBN identifies the book, so it cannot change.
 */
public class Book {

    private final String isbn;
    private String title;
    private String author;
    private int publicationYear;
    private Genre genre;

    public Book(String isbn, String title, String author, int publicationYear, Genre genre) {
        this.isbn = normalizeIsbn(isbn);
        update(title, author, publicationYear, genre);
    }

    /** Changes the details. Everything is checked first, so a bad value changes nothing. */
    public final void update(String title, String author, int publicationYear, Genre genre) {
        String newTitle = Validate.text(title, "Title");
        String newAuthor = Validate.text(author, "Author");
        Genre newGenre = Validate.notNull(genre, "Genre");
        if (publicationYear < 1 || publicationYear > Year.now().getValue() + 1) {
            throw new LibraryException("Invalid publication year: " + publicationYear);
        }
        this.title = newTitle;
        this.author = newAuthor;
        this.publicationYear = publicationYear;
        this.genre = newGenre;
    }

    /** Removes hyphens and spaces, so "978-0-13-468599-1" and "9780134685991" are the same book. */
    public static String normalizeIsbn(String isbn) {
        String digits = Validate.text(isbn, "ISBN").replaceAll("[\\s-]", "").toUpperCase();
        if (!digits.matches("\\d{9}[\\dX]|\\d{13}")) {
            throw new LibraryException("ISBN must have 10 or 13 digits: " + isbn);
        }
        return digits;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public int getPublicationYear() {
        return publicationYear;
    }

    public Genre getGenre() {
        return genre;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Book && isbn.equals(((Book) other).isbn);
    }

    @Override
    public int hashCode() {
        return isbn.hashCode();
    }

    @Override
    public String toString() {
        return title + " by " + author + " (" + publicationYear + ", ISBN " + isbn + ")";
    }
}
