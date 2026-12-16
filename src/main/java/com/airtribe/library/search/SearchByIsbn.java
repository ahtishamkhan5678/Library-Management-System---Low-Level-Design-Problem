package com.airtribe.library.search;

import com.airtribe.library.model.Book;

/** Needs the full ISBN; hyphens do not matter. */
public class SearchByIsbn implements SearchStrategy {

    @Override
    public boolean matches(Book book, String query) {
        return book.getIsbn().equals(Book.normalizeIsbn(query));
    }
}
