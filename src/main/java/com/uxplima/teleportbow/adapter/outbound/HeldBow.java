package com.uxplima.teleportbow.adapter.outbound;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class HeldBow {

    private final Set<UUID> holding = ConcurrentHashMap.newKeySet();

    public void set(UUID player, boolean holds) {
        Objects.requireNonNull(player, "player");
        if (holds) {
            holding.add(player);
        } else {
            holding.remove(player);
        }
    }

    public boolean holds(UUID player) {
        Objects.requireNonNull(player, "player");
        return holding.contains(player);
    }

    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        holding.remove(player);
    }
}
