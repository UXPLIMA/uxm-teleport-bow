package com.uxplima.teleportbow.domain;

import java.util.Objects;

public record RegionFilter(boolean enabled, RegionCheck check, NameFilter names) {

    public RegionFilter {
        Objects.requireNonNull(check, "check");
        Objects.requireNonNull(names, "names");
    }

    public boolean asksAboutDeparture() {
        return enabled && check.checksDeparture();
    }

    public boolean asksAboutDestination() {
        return enabled && check.checksDestination();
    }
}
