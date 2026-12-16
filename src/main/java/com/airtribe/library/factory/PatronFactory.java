package com.airtribe.library.factory;

import com.airtribe.library.model.FacultyPatron;
import com.airtribe.library.model.Patron;
import com.airtribe.library.model.PatronType;
import com.airtribe.library.model.StudentPatron;
import com.airtribe.library.model.Validate;

/** Factory pattern: the only place that knows which class belongs to each patron type. */
public class PatronFactory {

    private int nextId = 1;

    public Patron create(PatronType type, String name, String email) {
        String id = "P" + nextId;
        Patron patron = switch (Validate.notNull(type, "Patron type")) {
            case STUDENT -> new StudentPatron(id, name, email);
            case FACULTY -> new FacultyPatron(id, name, email);
        };
        nextId++; // only after success, so rejected input does not use up an ID
        return patron;
    }
}
