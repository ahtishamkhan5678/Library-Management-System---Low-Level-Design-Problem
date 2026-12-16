package com.airtribe.library.recommendation;

import com.airtribe.library.model.Book;
import com.airtribe.library.model.Patron;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * "People who read this also read": a patron who shares books with you votes for the other books they
 * read. The more books you share, the stronger the vote.
 */
public class SimilarPatronsStrategy implements RecommendationStrategy {

    private final Collection<Patron> allPatrons;

    public SimilarPatronsStrategy(Collection<Patron> allPatrons) {
        this.allPatrons = allPatrons;
    }

    @Override
    public Map<Book, Integer> score(Patron patron, Collection<Book> candidates) {
        Set<Book> candidateSet = new HashSet<>(candidates);
        Map<Book, Integer> scores = new HashMap<>();
        for (Patron other : allPatrons) {
            if (other.equals(patron)) {
                continue;
            }
            Set<Book> shared = new HashSet<>(other.getBooksRead());
            shared.retainAll(patron.getBooksRead());
            if (shared.isEmpty()) {
                continue;
            }
            for (Book book : other.getBooksRead()) {
                if (candidateSet.contains(book)) {
                    scores.merge(book, shared.size(), Integer::sum);
                }
            }
        }
        return scores;
    }
}
