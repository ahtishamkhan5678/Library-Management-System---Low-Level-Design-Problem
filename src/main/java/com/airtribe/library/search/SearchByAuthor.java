package com.airtribe.library.search;

import com.airtribe.library.model.Book;

/** Finds the text anywhere in the author's name, ignoring case. */
public class SearchByAuthor implements SearchStrategy {

    @Override
    public boolean matches(Book book, String query) {
        return book.getAuthor().toLowerCase().contains(query.trim().toLowerCase());
    }
}
