package com.uxplima.teleportbow.application;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.teleportbow.domain.NameFilter;
import com.uxplima.teleportbow.domain.Refusal;
import com.uxplima.teleportbow.domain.ShotDecision;
import com.uxplima.teleportbow.domain.TeleportRules;
import com.uxplima.uxmlib.common.PlayerCooldowns;

public final class ShootTeleportBow {

    private final PlayerCooldowns cooldowns;
    private final Supplier<TeleportRules> rules;
    private final Supplier<NameFilter> worlds;

    public ShootTeleportBow(PlayerCooldowns cooldowns, Supplier<TeleportRules> rules, Supplier<NameFilter> worlds) {
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.worlds = Objects.requireNonNull(worlds, "worlds");
    }

    public ShotDecision decide(UUID shooter, String world) {
        Objects.requireNonNull(shooter, "shooter");
        Objects.requireNonNull(world, "world");

        if (!worlds.get().permits(world)) {
            return new ShotDecision.Refused(new Refusal.WorldBlocked(world));
        }
        Duration left = cooldowns.take(shooter, rules.get().cooldown());
        if (!left.isZero()) {
            return new ShotDecision.Refused(new Refusal.OnCooldown(left));
        }
        return new ShotDecision.Fire();
    }
}
