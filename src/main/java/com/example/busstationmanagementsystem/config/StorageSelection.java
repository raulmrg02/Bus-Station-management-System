package com.example.busstationmanagementsystem.config;

import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicReference;

@Component
public class StorageSelection {
    private final AtomicReference<StorageType> selected;

    public StorageSelection(Environment environment) {
        StorageType initial = StorageType.FILE;
        if (environment.acceptsProfiles(Profiles.of("memory"))) {
            initial = StorageType.MEMORY;
        } else if (environment.acceptsProfiles(Profiles.of("mysql"))) {
            initial = StorageType.MYSQL;
        }
        selected = new AtomicReference<>(initial);
    }

    public StorageType getSelected() {
        return selected.get();
    }

    public void select(StorageType storageType) {
        selected.set(storageType);
    }
}
