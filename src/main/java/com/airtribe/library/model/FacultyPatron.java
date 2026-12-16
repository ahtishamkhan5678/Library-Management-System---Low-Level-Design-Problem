package com.airtribe.library.model;

/** Up to 10 books for 60 days. */
public class FacultyPatron extends Patron {

    public FacultyPatron(String id, String name, String email) {
        super(id, name, email);
    }

    @Override
    public int getMaxLoans() {
        return 10;
    }

    @Override
    public int getLoanDays() {
        return 60;
    }
}
