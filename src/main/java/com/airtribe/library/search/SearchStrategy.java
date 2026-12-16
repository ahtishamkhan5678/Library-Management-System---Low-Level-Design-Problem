package com.airtribe.library.search;

import com.airtribe.library.model.Book;

/** Strategy pattern: one way of matching a book. A new kind of search is a new class. */
public interface SearchStrategy {

    boolean matches(Book book, String query);
}
