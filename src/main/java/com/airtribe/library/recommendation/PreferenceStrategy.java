package com.airtribe.library.recommendation;

import com.airtribe.library.model.Book;
import com.airtribe.library.model.Genre;
import com.airtribe.library.model.Patron;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * Scores by the patron's own taste: 3 points for a preferred genre, 2 for each book read by the same
 * author and 1 for each book read in the same genre.
 */
public class PreferenceStrategy implements RecommendationStrategy {

    @Override
    public Map<Book, Integer> score(Patron patron, Collection<Book> candidates) {
        Map<String, Integer> authors = new HashMap<>();
        Map<Genre, Integer> genres = new HashMap<>();
        for (Book read : patron.getBooksRead()) {
            authors.merge(read.getAuthor(), 1, Integer::sum);
            genres.merge(read.getGenre(), 1, Integer::sum);
        }
        Map<Book, Integer> scores = new HashMap<>();
        for (Book book : candidates) {
            int score = 2 * authors.getOrDefault(book.getAuthor(), 0) + genres.getOrDefault(book.getGenre(), 0);
            if (patron.getPreferredGenres().contains(book.getGenre())) {
                score += 3;
            }
            if (score > 0) {
                scores.put(book, score);
            }
        }
        return scores;
    }
}
