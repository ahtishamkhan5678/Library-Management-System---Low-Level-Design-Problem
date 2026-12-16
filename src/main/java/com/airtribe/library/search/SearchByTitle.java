package com.airtribe.library.search;

import com.airtribe.library.model.Book;

/** Finds the text anywhere in the title, ignoring case. */
public class SearchByTitle implements SearchStrategy {

    @Override
    public boolean matches(Book book, String query) {
        return book.getTitle().toLowerCase().contains(query.trim().toLowerCase());
    }
}
