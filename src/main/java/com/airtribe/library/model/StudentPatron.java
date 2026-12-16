package com.airtribe.library.model;

/** Up to 3 books for 14 days. */
public class StudentPatron extends Patron {

    public StudentPatron(String id, String name, String email) {
        super(id, name, email);
    }

    @Override
    public int getMaxLoans() {
        return 3;
    }

    @Override
    public int getLoanDays() {
        return 14;
    }
}
