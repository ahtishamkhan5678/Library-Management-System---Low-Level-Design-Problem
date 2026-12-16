package com.airtribe.library.model;

public class Branch {

    private final String id;
    private final String name;

    public Branch(String id, String name) {
        this.id = Validate.text(id, "Branch ID");
        this.name = Validate.text(name, "Branch name");
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return name + " (" + id + ")";
    }
}
