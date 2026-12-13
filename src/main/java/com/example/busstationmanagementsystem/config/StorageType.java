package com.example.busstationmanagementsystem.config;

public enum StorageType {
    FILE("File"),
    MEMORY("In-memory"),
    MYSQL("MySQL");

    private final String label;

    StorageType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
