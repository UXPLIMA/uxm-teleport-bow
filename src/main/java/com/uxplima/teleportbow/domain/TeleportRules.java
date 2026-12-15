package com.uxplima.teleportbow.domain;

import java.time.Duration;
import java.util.Objects;

public record TeleportRules(
        Duration cooldown, Duration fallDamageGrace, int headroomBlocks, double voidFloorY, boolean refundCooldown) {

    public TeleportRules {
        Objects.requireNonNull(cooldown, "cooldown");
        Objects.requireNonNull(fallDamageGrace, "fallDamageGrace");
        if (cooldown.isNegative()) {
            throw new IllegalArgumentException("cooldown must not be negative, got: " + cooldown);
        }
        if (fallDamageGrace.isNegative()) {
            throw new IllegalArgumentException("fall-damage grace must not be negative, got: " + fallDamageGrace);
        }
        if (headroomBlocks < 1) {
            throw new IllegalArgumentException("headroom-blocks must be at least 1, got: " + headroomBlocks);
        }
        if (!Double.isFinite(voidFloorY)) {
            throw new IllegalArgumentException("void-floor-y must be a finite number, got: " + voidFloorY);
        }
    }
}
