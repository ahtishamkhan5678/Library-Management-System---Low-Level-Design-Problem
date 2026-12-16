package com.airtribe.library.service;

import com.airtribe.library.exception.NotFoundException;
import com.airtribe.library.factory.PatronFactory;
import com.airtribe.library.model.Genre;
import com.airtribe.library.model.Patron;
import com.airtribe.library.model.PatronType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class PatronService {

    private static final Logger log = LoggerFactory.getLogger(PatronService.class);

    private final Map<String, Patron> patrons = new LinkedHashMap<>();
    private final PatronFactory factory;

    public PatronService(PatronFactory factory) {
        this.factory = factory;
    }

    public Patron addPatron(PatronType type, String name, String email) {
        Patron patron = factory.create(type, name, email);
        patrons.put(patron.getId(), patron);
        log.info("Patron added: {} ({})", patron.getId(), type); // no name or email in the log
        return patron;
    }

    public Patron updatePatron(String id, String name, String email) {
        Patron patron = getPatron(id);
        patron.update(name, email);
        log.info("Patron updated: {}", id);
        return patron;
    }

    public void setPreferences(String id, Set<Genre> genres) {
        getPatron(id).setPreferredGenres(genres);
    }

    public Patron getPatron(String id) {
        Patron patron = patrons.get(id);
        if (patron == null) {
            throw new NotFoundException("patron", id);
        }
        return patron;
    }

    public Collection<Patron> getPatrons() {
        return Collections.unmodifiableCollection(patrons.values());
    }
}
