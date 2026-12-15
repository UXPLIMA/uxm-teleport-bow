package com.uxplima.teleportbow.domain;

import java.time.Duration;
import java.util.Objects;

public sealed interface Refusal {

    record OnCooldown(Duration remaining) implements Refusal {
        public OnCooldown {
            Objects.requireNonNull(remaining, "remaining");
            if (remaining.isNegative()) {
                throw new IllegalArgumentException("remaining must not be negative, got: " + remaining);
            }
        }
    }

    record WorldBlocked(String world) implements Refusal {
        public WorldBlocked {
            Objects.requireNonNull(world, "world");
        }
    }

    record DepartureBlocked() implements Refusal {}

    record DestinationBlocked() implements Refusal {}

    record BelowVoidFloor(double y, double floor) implements Refusal {}

    record NoHeadroom(int clearance, int required) implements Refusal {}
}
