package com.uxplima.teleportbow.domain;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public record NameFilter(FilterMode mode, Set<String> names) {

    public NameFilter {
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(names, "names");
        Set<String> folded = new LinkedHashSet<>();
        for (String name : names) {
            Objects.requireNonNull(name, "name");
            folded.add(fold(name));
        }
        names = Set.copyOf(folded);
    }

    public boolean permits(String name) {
        Objects.requireNonNull(name, "name");
        return mode.permits(names.contains(fold(name)));
    }

    public boolean permits(Collection<String> present) {
        Objects.requireNonNull(present, "present");
        boolean anyListed = false;
        for (String name : present) {
            if (names.contains(fold(Objects.requireNonNull(name, "name")))) {
                anyListed = true;
                break;
            }
        }
        return mode.permits(anyListed);
    }

    private static String fold(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
