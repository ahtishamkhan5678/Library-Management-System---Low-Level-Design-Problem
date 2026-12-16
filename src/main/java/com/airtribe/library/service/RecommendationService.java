package com.airtribe.library.service;

import com.airtribe.library.model.Book;
import com.airtribe.library.model.Patron;
import com.airtribe.library.recommendation.RecommendationStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Ranks the books a patron has not read yet, using the chosen strategy. */
public class RecommendationService {

    private static final Logger log = LoggerFactory.getLogger(RecommendationService.class);

    private final Inventory inventory;
    private final PatronService patrons;

    public RecommendationService(Inventory inventory, PatronService patrons) {
        this.inventory = inventory;
        this.patrons = patrons;
    }

    public List<Book> recommend(String patronId, RecommendationStrategy strategy, int limit) {
        if (limit < 1) {
            throw Refusal.because(log, "Limit must be at least 1");
        }
        Patron patron = patrons.getPatron(patronId);
        Set<Book> read = patron.getBooksRead();
        List<Book> unread = inventory.getBooks().stream()
                .filter(book -> !read.contains(book)).collect(Collectors.toList());
        Map<Book, Integer> scores = strategy.score(patron, unread);
        return unread.stream()
                .filter(scores::containsKey)
                .sorted(Comparator.comparing((Book book) -> scores.get(book)).reversed()
                        .thenComparing(Book::getTitle))
                .limit(limit)
                .collect(Collectors.toList());
    }
}
