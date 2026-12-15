package com.uxplima.teleportbow.adapter.outbound;

import java.time.Duration;
import java.util.Locale;
import java.util.Objects;

import org.bukkit.OfflinePlayer;

import com.uxplima.uxmlib.common.PlayerCooldowns;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderProvider;
import org.jspecify.annotations.Nullable;

public final class TeleportBowPlaceholders implements PlaceholderProvider {

    public static final String IDENTIFIER = "uxmteleportbow";

    private final PlayerCooldowns cooldowns;
    private final HeldBow heldBow;

    public TeleportBowPlaceholders(PlayerCooldowns cooldowns, HeldBow heldBow) {
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
        this.heldBow = Objects.requireNonNull(heldBow, "heldBow");
    }

    @Override
    public @Nullable String onRequest(@Nullable OfflinePlayer player, String parameter) {
        if (player == null) {
            return null;
        }
        Duration left = cooldowns.remaining(player.getUniqueId());

        return switch (parameter.toLowerCase(Locale.ROOT)) {
            case "holding" -> String.valueOf(heldBow.holds(player.getUniqueId()));
            case "on_cooldown" -> String.valueOf(!left.isZero());
            case "cooldown_ms" -> String.valueOf(left.toMillis());
            case "cooldown_seconds" -> String.format(Locale.ROOT, "%.1f", left.toMillis() / 1000.0d);
            default -> null;
        };
    }
}
