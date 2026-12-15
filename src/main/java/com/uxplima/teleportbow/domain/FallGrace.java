package com.uxplima.teleportbow.domain;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class FallGrace {

    private final Map<UUID, Long> expiresAtMillis = new ConcurrentHashMap<>();

    public void grant(UUID player, long nowMillis, Duration grace) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(grace, "grace");
        if (grace.isZero() || grace.isNegative()) {
            expiresAtMillis.remove(player);
            return;
        }
        expiresAtMillis.put(player, nowMillis + grace.toMillis());
    }

    public boolean spend(UUID player, long nowMillis) {
        Objects.requireNonNull(player, "player");
        Long expiresAt = expiresAtMillis.remove(player);
        return expiresAt != null && expiresAt > nowMillis;
    }

    public void clear(UUID player) {
        Objects.requireNonNull(player, "player");
        expiresAtMillis.remove(player);
    }

    public void purgeExpired(long nowMillis) {
        expiresAtMillis.entrySet().removeIf(entry -> entry.getValue() <= nowMillis);
    }

    public int tracked() {
        return expiresAtMillis.size();
    }
}
