package com.uxplima.teleportbow.domain;

import java.util.Objects;

public record Position(String world, double x, double y, double z, float yaw, float pitch) {

    public Position {
        Objects.requireNonNull(world, "world");
        if (world.isBlank()) {
            throw new IllegalArgumentException("a world name must not be blank");
        }
        requireFinite("x", x);
        requireFinite("y", y);
        requireFinite("z", z);
    }

    public Position facingAs(Position other) {
        Objects.requireNonNull(other, "other");
        return new Position(world, x, y, z, other.yaw(), other.pitch());
    }

    private static void requireFinite(String name, double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a finite number, got: " + value);
        }
    }
}
