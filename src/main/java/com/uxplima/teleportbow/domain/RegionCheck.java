package com.uxplima.teleportbow.domain;

public enum RegionCheck {
    DEPARTURE,
    DESTINATION,
    BOTH;

    public boolean checksDeparture() {
        return this == DEPARTURE || this == BOTH;
    }

    public boolean checksDestination() {
        return this == DESTINATION || this == BOTH;
    }
}
