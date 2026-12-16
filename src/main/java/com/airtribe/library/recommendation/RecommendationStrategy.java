package com.airtribe.library.recommendation;

import com.airtribe.library.model.Book;
import com.airtribe.library.model.Patron;

import java.util.Collection;
import java.util.Map;

/** Strategy pattern: one way of scoring books for a patron. */
public interface RecommendationStrategy {

    /** Returns a score for each book worth recommending. A higher score is a better match. */
    Map<Book, Integer> score(Patron patron, Collection<Book> candidates);
}
